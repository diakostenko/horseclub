package ru.sfedu.horseclub.cli;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.horseclub.Constants;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.api.IHistoryRepository;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.history.HistoryContent;
import ru.sfedu.horseclub.model.history.HistoryStatus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class DefaultCliRepositoryFactoryTest {
    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    private String historyCollection;

    @After
    public void dropHistoryCollection() {
        if (historyCollection == null) {
            return;
        }
        try (MongoClient client = MongoClients.create("mongodb://localhost:27017/")) {
            client.getDatabase("horseclub").getCollection(historyCollection).drop();
        }
    }

    @Test
    public void createsAndReadsEntitiesFromCsvAndXml() {
        DefaultCliRepositoryFactory factory = new DefaultCliRepositoryFactory(configuration("unused"));
        verifyFileProvider(factory, CliProvider.CSV);
        verifyFileProvider(factory, CliProvider.XML);
    }

    @Test
    public void initializesJdbcTablesBeforeCreatingRepository() {
        DefaultCliRepositoryFactory factory = new DefaultCliRepositoryFactory(configuration(
                "jdbc:hsqldb:mem:cli_factory_test"));
        try (ICrudRepository<Horse> repository = factory.create(CliProvider.JDBC, Horse.class)) {
            Horse horse = horse(99L, "JDBC Comet");
            repository.create(horse);
            assertEquals("JDBC Comet", repository.readById(99L).orElseThrow().getRegisteredName());
        }
    }

    @Test
    public void constructorRejectsNullConfiguration() {
        assertThrows(NullPointerException.class, () -> new DefaultCliRepositoryFactory(null));
    }

    @Test
    public void createRejectsNullProvider() {
        DefaultCliRepositoryFactory factory = new DefaultCliRepositoryFactory(configuration("unused"));

        assertThrows(NullPointerException.class, () -> factory.create(null, Horse.class));
    }

    @Test
    public void createRejectsNullEntityType() {
        DefaultCliRepositoryFactory factory = new DefaultCliRepositoryFactory(configuration("unused"));

        assertThrows(NullPointerException.class, () -> factory.create(CliProvider.CSV, null));
    }

    @Test
    public void createRejectsJdbcEntityWithoutMapper() {
        DefaultCliRepositoryFactory factory = new DefaultCliRepositoryFactory(configuration("unused"));

        assertThrows(IllegalArgumentException.class, () ->
                factory.create(CliProvider.JDBC, UnmappedEntity.class));
    }

    @Test
    public void storesSuccessfulAndFailedCliOperationsInMongoHistory() throws IOException {
        historyCollection = "cli_history_" + UUID.randomUUID().toString().replace("-", "");
        DefaultCliRepositoryFactory factory = new DefaultCliRepositoryFactory(configuration(
                "jdbc:hsqldb:mem:cli_history_test", historyCollection));
        CliCommandExecutor executor = new CliCommandExecutor(factory);
        Path jsonFile = temporaryFolder.getRoot().toPath().resolve("horse.json");
        Files.writeString(jsonFile, "{\"id\":31,\"registeredName\":\"History test\"}");

        executor.execute(new String[]{"csv", "Horse", "create", jsonFile.toString()});
        boolean failed = false;
        try {
            executor.execute(new String[]{"csv", "Unknown", "read-all"});
        } catch (IllegalArgumentException expected) {
            failed = true;
        }
        assertTrue(failed);

        try (IHistoryRepository history = factory.createHistoryRepository()) {
            List<HistoryContent> entries = history.getAll();
            assertEquals(2, entries.size());
            assertTrue(entries.stream().anyMatch(entry ->
                    entry.getStatus() == HistoryStatus.SUCCESS
                            && "Horse".equals(entry.getClassName())
                            && "create".equals(entry.getMethodName())));
            assertTrue(entries.stream().anyMatch(entry ->
                    entry.getStatus() == HistoryStatus.FAULT
                            && "Unknown".equals(entry.getClassName())));
        }
    }

    private void verifyFileProvider(DefaultCliRepositoryFactory factory, CliProvider provider) {
        try (ICrudRepository<Horse> repository = factory.create(provider, Horse.class)) {
            Horse horse = horse(17L, provider.name());
            repository.create(horse);
        }
        try (ICrudRepository<Horse> repository = factory.create(provider, Horse.class)) {
            assertEquals(provider.name(), repository.readById(17L).orElseThrow().getRegisteredName());
        }
    }

    private Horse horse(Long id, String name) {
        Horse horse = new Horse();
        horse.setId(id);
        horse.setRegisteredName(name);
        return horse;
    }

    private Function<String, String> configuration(String jdbcUrl) {
        return configuration(jdbcUrl, "history");
    }

    private Function<String, String> configuration(String jdbcUrl, String collection) {
        Map<String, String> entries = new HashMap<>();
        entries.put(Constants.WORK_DIR, temporaryFolder.getRoot().toPath().toString());
        entries.put(Constants.DB_PLATFORM, "HSQLDB");
        entries.put(Constants.DB_URL, jdbcUrl);
        entries.put(Constants.DB_USER, "SA");
        entries.put(Constants.DB_PASSWORD, "");
        entries.put(Constants.MONGO_URI, "mongodb://localhost:27017/");
        entries.put(Constants.MONGO_DB_NAME, "horseclub");
        entries.put(Constants.MONGO_HISTORY_COLLECTION, collection);
        return entries::get;
    }

    private static class UnmappedEntity implements LongIdentifiable {
        @Override
        public Long getId() {
            return 1L;
        }
    }
}
