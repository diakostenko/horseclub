package ru.sfedu.horseclub.cli;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.horses.Horse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CliCommandExecutorTest {
    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void executesCrudOperationsAndClosesRepository() throws IOException {
        TestRepository repository = new TestRepository();
        CliCommandExecutor executor = new CliCommandExecutor(new TestRepositoryFactory(repository));
        Path jsonFile = temporaryFolder.getRoot().toPath().resolve("horse.json");

        Files.writeString(jsonFile, "{\"id\":7,\"registeredName\":\"Comet\"}");
        executor.execute(new String[]{"csv", "horse", "create", jsonFile.toString()});
        assertEquals("Comet", ((Horse) repository.readById(7L).orElseThrow()).getRegisteredName());
        assertEquals(1, repository.closeCount);

        executor.execute(new String[]{"csv", "Horse", "read-by-id", "7"});
        executor.execute(new String[]{"csv", "Horse", "read-all"});
        assertEquals(3, repository.closeCount);

        Files.writeString(jsonFile, "{\"id\":7,\"registeredName\":\"Comet II\"}");
        executor.execute(new String[]{"csv", "Horse", "update", jsonFile.toString()});
        assertEquals("Comet II", ((Horse) repository.readById(7L).orElseThrow()).getRegisteredName());

        executor.execute(new String[]{"csv", "Horse", "delete-by-id", "7"});
        assertTrue(repository.readAll().isEmpty());
        assertEquals(5, repository.closeCount);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsUnknownEntity() throws IOException {
        new CliCommandExecutor(new TestRepositoryFactory(new TestRepository()))
                .execute(new String[]{"csv", "Unknown", "read-all"});
    }

    private static class TestRepositoryFactory implements CliRepositoryFactory {
        private final TestRepository repository;

        private TestRepositoryFactory(TestRepository repository) {
            this.repository = repository;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T extends LongIdentifiable> ICrudRepository<T> create(CliProvider provider, Class<T> entityType) {
            return (ICrudRepository<T>) repository;
        }
    }

    private static class TestRepository implements ICrudRepository<LongIdentifiable> {
        private final List<LongIdentifiable> entities = new ArrayList<>();
        private int closeCount;

        @Override
        public void create(LongIdentifiable entity) {
            entities.add(entity);
        }

        @Override
        public Optional<LongIdentifiable> readById(Long id) {
            return entities.stream().filter(entity -> entity.getId().equals(id)).findFirst();
        }

        @Override
        public List<LongIdentifiable> readAll() {
            return new ArrayList<>(entities);
        }

        @Override
        public boolean update(LongIdentifiable entity) {
            for (int i = 0; i < entities.size(); i++) {
                if (entities.get(i).getId().equals(entity.getId())) {
                    entities.set(i, entity);
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean deleteById(Long id) {
            return entities.removeIf(entity -> entity.getId().equals(id));
        }

        @Override
        public void close() {
            closeCount++;
        }
    }
}
