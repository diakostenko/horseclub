package ru.sfedu.horseclub;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.api.IHistoryRepository;
import ru.sfedu.horseclub.cli.CliCommandExecutor;
import ru.sfedu.horseclub.cli.CliProvider;
import ru.sfedu.horseclub.cli.DefaultCliRepositoryFactory;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.history.HistoryContent;
import ru.sfedu.horseclub.model.history.HistoryStatus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CliIntegrationTest {
    private static final String MONGO_URI = "mongodb://localhost:27017/";

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    private String mongoDatabase;

    @After
    public void dropMongoDatabase() {
        if (mongoDatabase == null) {
            return;
        }
        try (MongoClient client = MongoClients.create(MONGO_URI)) {
            client.getDatabase(mongoDatabase).drop();
        }
    }

    @Test
    public void cliCrudCommandsPersistAndExposeDataAcrossProviders() throws Exception {
        String uniqueSuffix = UUID.randomUUID().toString().replace("-", "");
        mongoDatabase = "horseclub_cli_" + uniqueSuffix;
        DefaultCliRepositoryFactory repositories = new DefaultCliRepositoryFactory(
                configuration("jdbc:hsqldb:mem:cli_" + uniqueSuffix, mongoDatabase));
        HorseClubClient client = new HorseClubClient(new CliCommandExecutor(repositories)::execute);
        Map<CliProvider, String> originalNames = new HashMap<>();
        Map<CliProvider, String> updatedNames = new HashMap<>();

        for (CliProvider provider : CliProvider.values()) {
            long id = provider.ordinal() + 1L;
            String originalName = provider.name() + " Comet";
            String updatedName = originalName + " Updated";
            Path jsonFile = temporaryFolder.getRoot().toPath()
                    .resolve(provider.name().toLowerCase() + "-horse.json");

            originalNames.put(provider, originalName);
            updatedNames.put(provider, updatedName);
            writeHorse(jsonFile, id, originalName);
            runSuccessfully(client, provider, "create", jsonFile.toString());
            runSuccessfully(client, provider, "read-by-id", Long.toString(id));

            writeHorse(jsonFile, id, updatedName);
            runSuccessfully(client, provider, "update", jsonFile.toString());
            runSuccessfully(client, provider, "read-all");

            try (ICrudRepository<Horse> repository = repositories.create(provider, Horse.class)) {
                assertEquals(updatedName, repository.readById(id).orElseThrow().getRegisteredName());
            }

            runSuccessfully(client, provider, "delete-by-id", Long.toString(id));
            runFails(client, provider, "read-by-id", Long.toString(id));
            try (ICrudRepository<Horse> repository = repositories.create(provider, Horse.class)) {
                assertFalse(repository.readById(id).isPresent());
            }
        }

        try (IHistoryRepository history = repositories.createHistoryRepository()) {
            List<HistoryContent> entries = history.getByClassName(Horse.class.getSimpleName());
            assertEquals(24, entries.size());
            assertEquals(20, entries.stream().filter(entry -> entry.getStatus() == HistoryStatus.SUCCESS).count());
            assertEquals(4, entries.stream().filter(entry -> entry.getStatus() == HistoryStatus.FAULT).count());
            assertVisibleReads(history, originalNames.values(), updatedNames.values());
            assertDeleteSnapshots(history, updatedNames.values());
        }
    }

    private void runSuccessfully(HorseClubClient client, CliProvider provider, String operation, String... data) {
        List<String> arguments = new ArrayList<>();
        arguments.add(provider.name());
        arguments.add("Horse");
        arguments.add(operation);
        arguments.addAll(List.of(data));
        assertEquals("CLI command failed: " + arguments,
                HorseClubClient.EXIT_SUCCESS, client.run(arguments.toArray(new String[0])));
    }

    private void runFails(HorseClubClient client, CliProvider provider, String operation, String... data) {
        List<String> arguments = new ArrayList<>();
        arguments.add(provider.name());
        arguments.add("Horse");
        arguments.add(operation);
        arguments.addAll(List.of(data));
        assertEquals("Missing entity should fail: " + arguments,
                HorseClubClient.EXIT_FAILURE, client.run(arguments.toArray(new String[0])));
    }

    private void writeHorse(Path jsonFile, long id, String registeredName) throws IOException {
        Files.writeString(jsonFile,
                "{\"id\":" + id + ",\"registeredName\":\"" + registeredName + "\"}");
    }

    private void assertVisibleReads(
            IHistoryRepository history, Iterable<String> originalNames, Iterable<String> updatedNames) {
        Set<String> namesVisibleById = history.getByMethodName("readById").stream()
                .filter(entry -> entry.getStatus() == HistoryStatus.SUCCESS)
                .map(entry -> entry.getObject().get("entityState"))
                .filter(Map.class::isInstance)
                .map(Map.class::cast)
                .map(state -> (String) state.get("registeredName"))
                .collect(Collectors.toSet());
        for (String name : originalNames) {
            assertTrue("CLI read-by-id did not expose " + name, namesVisibleById.contains(name));
        }

        Set<String> namesVisibleInLists = new java.util.HashSet<>();
        for (HistoryContent entry : history.getByMethodName("readAll")) {
            Object state = entry.getObject().get("entityState");
            if (state instanceof List<?>) {
                for (Object entity : (List<?>) state) {
                    if (entity instanceof Map<?, ?>) {
                        namesVisibleInLists.add((String) ((Map<?, ?>) entity).get("registeredName"));
                    }
                }
            }
        }
        for (String name : updatedNames) {
            assertTrue("CLI read-all did not expose " + name, namesVisibleInLists.contains(name));
        }
    }

    private void assertDeleteSnapshots(IHistoryRepository history, Iterable<String> updatedNames) {
        List<HistoryContent> deletes = history.getByMethodName("deleteById");
        assertEquals(4, deletes.size());
        Set<String> deletedNames = deletes.stream()
                .map(entry -> entry.getObject().get("entityState"))
                .filter(Map.class::isInstance)
                .map(Map.class::cast)
                .map(state -> (String) state.get("registeredName"))
                .collect(Collectors.toSet());
        for (String name : updatedNames) {
            assertTrue("Delete history should preserve the deleted entity: " + name, deletedNames.contains(name));
        }
    }

    private Function<String, String> configuration(String jdbcUrl, String database) {
        Map<String, String> entries = new HashMap<>();
        entries.put(Constants.WORK_DIR, temporaryFolder.getRoot().toPath().toString());
        entries.put(Constants.DB_PLATFORM, "HSQLDB");
        entries.put(Constants.DB_URL, jdbcUrl);
        entries.put(Constants.DB_USER, "SA");
        entries.put(Constants.DB_PASSWORD, "");
        entries.put(Constants.MONGO_URI, MONGO_URI);
        entries.put(Constants.MONGO_DB_NAME, database);
        entries.put(Constants.MONGO_HISTORY_COLLECTION, "history");
        return entries::get;
    }
}
