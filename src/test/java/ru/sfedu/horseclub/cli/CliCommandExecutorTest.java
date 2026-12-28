package ru.sfedu.horseclub.cli;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.api.IHistoryRepository;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.history.HistoryContent;
import ru.sfedu.horseclub.model.history.HistoryStatus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class CliCommandExecutorTest {
    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void executesCrudOperationsAndClosesRepository() throws IOException {
        TestRepository repository = new TestRepository();
        TestRepositoryFactory repositories = new TestRepositoryFactory(repository);
        CliCommandExecutor executor = new CliCommandExecutor(repositories);
        Path jsonFile = temporaryFolder.getRoot().toPath().resolve("horse.json");

        Files.writeString(jsonFile, "{\"id\":7,\"registeredName\":\"Comet\"}");
        Object createResult = executor.execute(new String[]{"csv", "horse", "create", jsonFile.toString()});
        assertTrue(createResult instanceof Horse);
        assertEquals("Comet", ((Horse) repository.readById(7L).orElseThrow()).getRegisteredName());
        assertEquals(1, repository.closeCount);

        Object readByIdResult = executor.execute(new String[]{"csv", "Horse", "read-by-id", "7"});
        Object readAllResult = executor.execute(new String[]{"csv", "Horse", "read-all"});
        assertTrue(readByIdResult instanceof Horse);
        assertTrue(readAllResult instanceof List<?>);
        assertEquals(1, ((List<?>) readAllResult).size());
        assertEquals(3, repository.closeCount);

        Files.writeString(jsonFile, "{\"id\":7,\"registeredName\":\"Comet II\"}");
        executor.execute(new String[]{"csv", "Horse", "update", jsonFile.toString()});
        assertEquals("Comet II", ((Horse) repository.readById(7L).orElseThrow()).getRegisteredName());

        executor.execute(new String[]{"csv", "Horse", "delete-by-id", "7"});
        assertTrue(repository.readAll().isEmpty());
        assertEquals(5, repository.closeCount);
        assertEquals(5, repositories.history.contents.size());
        assertTrue(repositories.history.contents.stream()
                .allMatch(content -> content.getStatus() == HistoryStatus.SUCCESS));
        HistoryContent delete = repositories.history.contents.get(4);
        assertEquals("CSV", repositories.history.contents.get(0).getObject().get("provider"));
        assertEquals("Horse", delete.getClassName());
        assertEquals("deleteById", delete.getMethodName());
        assertEquals("Comet II", ((java.util.Map<?, ?>) delete.getObject().get("entityState")).get("registeredName"));
    }

    @Test
    public void historyIdentifiesCompositeStorageInsteadOfCsvOnly() throws IOException {
        TestRepositoryFactory delegate = new TestRepositoryFactory(new TestRepository());
        CompositeRepositoryFactory repositories = new CompositeRepositoryFactory(
                delegate, ignored -> "mongodb://localhost:27017", uri -> { });

        new CliCommandExecutor(repositories).execute(new String[]{"csv", "Horse", "read-all"});

        assertEquals("COMPOSITE", delegate.history.contents.get(0).getObject().get("provider"));
    }

    @Test
    public void executesCreateWithReadyEntityAndReturnsResult() throws IOException {
        TestRepository repository = new TestRepository();
        TestRepositoryFactory repositories = new TestRepositoryFactory(repository);
        CliCommandExecutor executor = new CliCommandExecutor(repositories);
        Horse horse = new Horse();
        horse.setId(8L);
        horse.setRegisteredName("Comet");

        Object result = executor.execute(new String[]{"csv", "Horse", "create"}, horse);

        assertSame(horse, result);
        assertSame(horse, repository.readById(8L).orElseThrow());
        assertEquals(HistoryStatus.SUCCESS, repositories.history.contents.get(0).getStatus());
    }

    @Test
    public void rejectsWrongReadyEntityTypeAndRecordsFault() {
        TestRepositoryFactory repositories = new TestRepositoryFactory(new TestRepository());
        Horse horse = new Horse();
        horse.setId(8L);

        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> new CliCommandExecutor(repositories)
                        .execute(new String[]{"csv", "Person", "create"}, horse));

        assertTrue(failure.getMessage().contains("Input entity must be Person"));
        assertEquals(HistoryStatus.FAULT, repositories.history.contents.get(0).getStatus());
    }

    @Test
    public void missingReadUpdateAndDeleteAreRecordedAsFaults() throws IOException {
        TestRepositoryFactory repositories = new TestRepositoryFactory(new TestRepository());
        CliCommandExecutor executor = new CliCommandExecutor(repositories);

        IllegalArgumentException readFailure = assertThrows(IllegalArgumentException.class,
                () -> executor.execute(new String[]{"csv", "Horse", "read-by-id", "404"}));
        assertTrue(readFailure.getMessage().contains("не найден"));
        Horse missing = new Horse();
        missing.setId(404L);
        IllegalArgumentException updateFailure = assertThrows(IllegalArgumentException.class,
                () -> executor.execute(new String[]{"csv", "Horse", "update"}, missing));
        assertTrue(updateFailure.getMessage().contains("не найден"));
        IllegalArgumentException deleteFailure = assertThrows(IllegalArgumentException.class,
                () -> executor.execute(new String[]{"csv", "Horse", "delete-by-id", "404"}));
        assertTrue(deleteFailure.getMessage().contains("не найден"));

        assertEquals(3, repositories.history.contents.size());
        assertTrue(repositories.history.contents.stream()
                .allMatch(content -> content.getStatus() == HistoryStatus.FAULT));
        assertEquals("readById", repositories.history.contents.get(0).getMethodName());
        assertEquals("update", repositories.history.contents.get(1).getMethodName());
        assertEquals("deleteById", repositories.history.contents.get(2).getMethodName());
    }

    @Test
    public void recordsUnknownEntityAsFault() throws IOException {
        TestRepositoryFactory repositories = new TestRepositoryFactory(new TestRepository());
        try {
            new CliCommandExecutor(repositories).execute(new String[]{"csv", "Unknown", "read-all"});
            fail("Expected unsupported entity to fail");
        } catch (IllegalArgumentException expected) {
            assertEquals(1, repositories.history.contents.size());
            HistoryContent content = repositories.history.contents.get(0);
            assertEquals(HistoryStatus.FAULT, content.getStatus());
            assertEquals("Unknown", content.getClassName());
            assertNotNull(content.getObject().get("error"));
        }
    }

    @Test
    public void recordsRepositoryFailureAsFault() throws IOException {
        TestRepository repository = new TestRepository();
        repository.failReadAll = true;
        TestRepositoryFactory repositories = new TestRepositoryFactory(repository);
        try {
            new CliCommandExecutor(repositories).execute(new String[]{"csv", "Horse", "read-all"});
            fail("Expected repository operation to fail");
        } catch (IllegalStateException expected) {
            assertEquals(1, repositories.history.contents.size());
            HistoryContent content = repositories.history.contents.get(0);
            assertEquals(HistoryStatus.FAULT, content.getStatus());
            assertEquals("Horse", content.getClassName());
            assertEquals("readAll", content.getMethodName());
            assertNotNull(content.getObject().get("error"));
        }
    }

    @Test
    public void recordsInvalidJsonAsFault() throws IOException {
        TestRepositoryFactory repositories = new TestRepositoryFactory(new TestRepository());
        Path jsonFile = temporaryFolder.getRoot().toPath().resolve("invalid-horse.json");
        Files.writeString(jsonFile, "{ invalid json");
        CliCommandExecutor executor = new CliCommandExecutor(repositories);

        assertThrows(IOException.class,
                () -> executor.execute(new String[]{"csv", "Horse", "create", jsonFile.toString()}));

        assertEquals(1, repositories.history.contents.size());
        HistoryContent content = repositories.history.contents.get(0);
        assertEquals(HistoryStatus.FAULT, content.getStatus());
        assertEquals("Horse", content.getClassName());
        assertEquals("create", content.getMethodName());
        assertNotNull(content.getObject().get("error"));
    }

    @Test
    public void historyFailureDoesNotFailSuccessfulCommand() throws IOException {
        TestRepository repository = new TestRepository();
        TestRepositoryFactory repositories = new TestRepositoryFactory(repository);
        repositories.history.saveFailure = new IllegalStateException("history unavailable");

        new CliCommandExecutor(repositories).execute(new String[]{"csv", "Horse", "read-all"});

        assertEquals(1, repository.closeCount);
        assertEquals(1, repositories.history.saveAttempts);
        assertTrue(repositories.history.contents.isEmpty());
    }

    @Test
    public void historyFailureDoesNotMaskOperationFailure() {
        TestRepository repository = new TestRepository();
        repository.failReadAll = true;
        TestRepositoryFactory repositories = new TestRepositoryFactory(repository);
        IllegalStateException historyFailure = new IllegalStateException("history unavailable");
        repositories.history.saveFailure = historyFailure;

        IllegalStateException operationFailure = assertThrows(IllegalStateException.class,
                () -> new CliCommandExecutor(repositories).execute(new String[]{"csv", "Horse", "read-all"}));

        assertEquals("test repository failure", operationFailure.getMessage());
        assertEquals(1, operationFailure.getSuppressed().length);
        assertSame(historyFailure, operationFailure.getSuppressed()[0]);
    }

    private static class TestRepositoryFactory implements CliRepositoryFactory {
        private final TestRepository repository;
        private final TestHistoryRepository history = new TestHistoryRepository();

        private TestRepositoryFactory(TestRepository repository) {
            this.repository = repository;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T extends LongIdentifiable> ICrudRepository<T> create(CliProvider provider, Class<T> entityType) {
            return (ICrudRepository<T>) repository;
        }

        @Override
        public IHistoryRepository createHistoryRepository() {
            return history;
        }
    }

    private static class TestRepository implements ICrudRepository<LongIdentifiable> {
        private final List<LongIdentifiable> entities = new ArrayList<>();
        private int closeCount;
        private boolean failReadAll;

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
            if (failReadAll) {
                throw new IllegalStateException("test repository failure");
            }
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

    private static class TestHistoryRepository implements IHistoryRepository {
        private final List<HistoryContent> contents = new ArrayList<>();
        private RuntimeException saveFailure;
        private int saveAttempts;

        @Override
        public void save(HistoryContent content) {
            saveAttempts++;
            if (saveFailure != null) {
                throw saveFailure;
            }
            contents.add(content);
        }

        @Override
        public Optional<HistoryContent> getById(UUID id) {
            return contents.stream().filter(content -> content.getId().equals(id)).findFirst();
        }

        @Override
        public List<HistoryContent> getAll() {
            return new ArrayList<>(contents);
        }

        @Override
        public List<HistoryContent> getByClassName(String className) {
            return contents.stream().filter(content -> content.getClassName().equals(className))
                    .collect(Collectors.toList());
        }

        @Override
        public List<HistoryContent> getByMethodName(String methodName) {
            return contents.stream().filter(content -> content.getMethodName().equals(methodName))
                    .collect(Collectors.toList());
        }

        @Override
        public boolean update(HistoryContent content) {
            for (int i = 0; i < contents.size(); i++) {
                if (contents.get(i).getId().equals(content.getId())) {
                    contents.set(i, content);
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean deleteById(UUID id) {
            return contents.removeIf(content -> content.getId().equals(id));
        }

        @Override
        public boolean delete(HistoryContent content) {
            return deleteById(content.getId());
        }

        @Override
        public void close() {
        }
    }
}
