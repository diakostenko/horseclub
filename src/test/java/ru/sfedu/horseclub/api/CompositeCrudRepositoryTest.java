package ru.sfedu.horseclub.api;

import org.junit.Test;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.LongIdentifiable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class CompositeCrudRepositoryTest {
    @Test
    public void createRollsBackSuccessfulRepositoriesInReverseOrder() {
        List<String> operations = new ArrayList<>();
        MemoryRepository jdbc = new MemoryRepository("jdbc", operations);
        MemoryRepository xml = new MemoryRepository("xml", operations);
        MemoryRepository csv = new MemoryRepository("csv", operations);
        MemoryRepository mongo = new MemoryRepository("mongo", operations);
        RepositoryException failure = new RepositoryException("Mongo write failed");
        mongo.createFailure = failure;
        CompositeCrudRepository<TestEntity> repository = composite(jdbc, xml, csv, mongo);

        assertSame(failure, assertThrows(RepositoryException.class,
                () -> repository.create(new TestEntity(1L, "Horse"))));
        assertEquals(Arrays.asList(
                "jdbc.create",
                "xml.create",
                "csv.create",
                "mongo.create",
                "csv.delete",
                "xml.delete",
                "jdbc.delete"), operations);
        assertTrue(jdbc.entities.isEmpty());
        assertTrue(xml.entities.isEmpty());
        assertTrue(csv.entities.isEmpty());
    }

    @Test
    public void readOperationsUseXmlRepository() {
        List<String> operations = new ArrayList<>();
        MemoryRepository jdbc = new MemoryRepository("jdbc", operations);
        MemoryRepository xml = new MemoryRepository("xml", operations);
        MemoryRepository csv = new MemoryRepository("csv", operations);
        MemoryRepository mongo = new MemoryRepository("mongo", operations);
        jdbc.seed(new TestEntity(2L, "JDBC"));
        xml.seed(new TestEntity(2L, "XML"));
        CompositeCrudRepository<TestEntity> repository = composite(jdbc, xml, csv, mongo);

        assertEquals("XML", repository.readById(2L).orElseThrow().value);
        assertEquals("XML", repository.readAll().get(0).value);
        assertEquals(Arrays.asList("xml.read", "xml.readAll"), operations);
    }

    @Test
    public void updateRestoresEarlierRepositoriesWhenAnotherReturnsFalse() {
        List<String> operations = new ArrayList<>();
        MemoryRepository jdbc = seeded("jdbc", operations);
        MemoryRepository xml = seeded("xml", operations);
        MemoryRepository csv = seeded("csv", operations);
        MemoryRepository mongo = seeded("mongo", operations);
        xml.updateResult = false;
        CompositeCrudRepository<TestEntity> repository = composite(jdbc, xml, csv, mongo);

        assertFalse(repository.update(new TestEntity(3L, "Updated")));

        assertEquals("Original", jdbc.entities.get(3L).value);
        assertEquals("Original", xml.entities.get(3L).value);
        assertEquals("Original", csv.entities.get(3L).value);
        assertEquals("Original", mongo.entities.get(3L).value);
    }

    @Test
    public void updateCreatesEntityInARepositoryWhereItIsMissing() {
        List<String> operations = new ArrayList<>();
        MemoryRepository jdbc = seeded("jdbc", operations);
        MemoryRepository xml = seeded("xml", operations);
        MemoryRepository csv = seeded("csv", operations);
        MemoryRepository mongo = new MemoryRepository("mongo", operations);
        CompositeCrudRepository<TestEntity> repository = composite(jdbc, xml, csv, mongo);

        assertTrue(repository.update(new TestEntity(3L, "Updated")));

        assertEquals("Updated", jdbc.entities.get(3L).value);
        assertEquals("Updated", xml.entities.get(3L).value);
        assertEquals("Updated", csv.entities.get(3L).value);
        assertEquals("Updated", mongo.entities.get(3L).value);
    }

    @Test
    public void updateRollsBackRepositoriesCreatedForMissingDataWhenLaterUpdateFails() {
        List<String> operations = new ArrayList<>();
        MemoryRepository jdbc = seeded("jdbc", operations);
        MemoryRepository xml = seeded("xml", operations);
        MemoryRepository csv = new MemoryRepository("csv", operations);
        MemoryRepository mongo = seeded("mongo", operations);
        RepositoryException failure = new RepositoryException("Mongo update failed");
        mongo.updateFailure = failure;
        CompositeCrudRepository<TestEntity> repository = composite(jdbc, xml, csv, mongo);

        assertSame(failure, assertThrows(RepositoryException.class,
                () -> repository.update(new TestEntity(3L, "Updated"))));

        assertFalse(csv.entities.containsKey(3L));
        assertEquals("Original", jdbc.entities.get(3L).value);
        assertEquals("Original", xml.entities.get(3L).value);
        assertEquals("Original", mongo.entities.get(3L).value);
    }

    @Test
    public void deleteDoesNotTouchOtherRepositoriesWhenJdbcRejectsIt() {
        List<String> operations = new ArrayList<>();
        MemoryRepository jdbc = seeded("jdbc", operations);
        MemoryRepository xml = seeded("xml", operations);
        MemoryRepository csv = seeded("csv", operations);
        MemoryRepository mongo = seeded("mongo", operations);
        RepositoryException failure = new RepositoryException("Foreign key prevents deletion");
        jdbc.deleteFailure = failure;
        CompositeCrudRepository<TestEntity> repository = composite(jdbc, xml, csv, mongo);

        assertSame(failure, assertThrows(RepositoryException.class, () -> repository.deleteById(3L)));

        assertEquals(Arrays.asList("xml.read", "jdbc.read", "csv.read", "mongo.read", "jdbc.delete"), operations);
        assertEquals("Original", xml.entities.get(3L).value);
        assertEquals("Original", csv.entities.get(3L).value);
        assertEquals("Original", mongo.entities.get(3L).value);
    }

    @Test
    public void deleteSkipsRepositoriesWithoutTheXmlBackedEntity() {
        List<String> operations = new ArrayList<>();
        MemoryRepository jdbc = seeded("jdbc", operations);
        MemoryRepository xml = seeded("xml", operations);
        MemoryRepository csv = new MemoryRepository("csv", operations);
        MemoryRepository mongo = new MemoryRepository("mongo", operations);
        CompositeCrudRepository<TestEntity> repository = composite(jdbc, xml, csv, mongo);

        assertTrue(repository.deleteById(3L));

        assertFalse(jdbc.entities.containsKey(3L));
        assertFalse(xml.entities.containsKey(3L));
        assertTrue(csv.entities.isEmpty());
        assertTrue(mongo.entities.isEmpty());
        assertFalse(operations.contains("csv.delete"));
        assertFalse(operations.contains("mongo.delete"));
    }

    @Test
    public void updateAndDeleteRequireTheEntityInXml() {
        List<String> operations = new ArrayList<>();
        MemoryRepository jdbc = seeded("jdbc", operations);
        MemoryRepository xml = new MemoryRepository("xml", operations);
        CompositeCrudRepository<TestEntity> repository = composite(
                jdbc, xml, new MemoryRepository("csv", operations), new MemoryRepository("mongo", operations));

        assertFalse(repository.update(new TestEntity(3L, "Updated")));
        assertFalse(repository.deleteById(3L));
        assertEquals("Original", jdbc.entities.get(3L).value);
        assertFalse(operations.contains("jdbc.update"));
        assertFalse(operations.contains("jdbc.delete"));
    }

    @Test
    public void deleteRestoresPreviouslyDeletedRepositoriesAfterSecondaryFailure() {
        List<String> operations = new ArrayList<>();
        MemoryRepository jdbc = seeded("jdbc", operations);
        MemoryRepository xml = seeded("xml", operations);
        MemoryRepository csv = seeded("csv", operations);
        MemoryRepository mongo = seeded("mongo", operations);
        csv.deleteFailure = new RepositoryException("CSV write failed");
        CompositeCrudRepository<TestEntity> repository = composite(jdbc, xml, csv, mongo);

        assertThrows(RepositoryException.class, () -> repository.deleteById(3L));

        assertEquals("Original", jdbc.entities.get(3L).value);
        assertEquals("Original", xml.entities.get(3L).value);
        assertEquals("Original", csv.entities.get(3L).value);
        assertEquals("Original", mongo.entities.get(3L).value);
    }

    private CompositeCrudRepository<TestEntity> composite(
            MemoryRepository jdbc,
            MemoryRepository xml,
            MemoryRepository csv,
            MemoryRepository mongo) {
        return new CompositeCrudRepository<>(jdbc, xml, Arrays.asList(csv, mongo));
    }

    private MemoryRepository seeded(String name, List<String> operations) {
        MemoryRepository repository = new MemoryRepository(name, operations);
        repository.seed(new TestEntity(3L, "Original"));
        return repository;
    }

    private static final class TestEntity implements LongIdentifiable {
        private final Long id;
        private final String value;

        private TestEntity(Long id, String value) {
            this.id = id;
            this.value = value;
        }

        @Override
        public Long getId() {
            return id;
        }

        private TestEntity copy() {
            return new TestEntity(id, value);
        }
    }

    private static final class MemoryRepository implements ICrudRepository<TestEntity> {
        private final String name;
        private final List<String> operations;
        private final Map<Long, TestEntity> entities = new HashMap<>();
        private RuntimeException createFailure;
        private RuntimeException updateFailure;
        private RuntimeException deleteFailure;
        private boolean updateResult = true;

        private MemoryRepository(String name, List<String> operations) {
            this.name = name;
            this.operations = operations;
        }

        @Override
        public void create(TestEntity entity) {
            operations.add(name + ".create");
            if (createFailure != null) {
                throw createFailure;
            }
            entities.put(entity.getId(), entity.copy());
        }

        @Override
        public Optional<TestEntity> readById(Long id) {
            operations.add(name + ".read");
            return Optional.ofNullable(entities.get(id)).map(TestEntity::copy);
        }

        @Override
        public List<TestEntity> readAll() {
            operations.add(name + ".readAll");
            List<TestEntity> result = new ArrayList<>();
            entities.values().forEach(entity -> result.add(entity.copy()));
            return result;
        }

        @Override
        public boolean update(TestEntity entity) {
            operations.add(name + ".update");
            if (updateFailure != null) {
                throw updateFailure;
            }
            if (!updateResult || !entities.containsKey(entity.getId())) {
                return false;
            }
            entities.put(entity.getId(), entity.copy());
            return true;
        }

        @Override
        public boolean deleteById(Long id) {
            operations.add(name + ".delete");
            if (deleteFailure != null) {
                throw deleteFailure;
            }
            return entities.remove(id) != null;
        }

        @Override
        public void close() {
            operations.add(name + ".close");
        }

        private void seed(TestEntity entity) {
            entities.put(entity.getId(), entity.copy());
        }
    }
}
