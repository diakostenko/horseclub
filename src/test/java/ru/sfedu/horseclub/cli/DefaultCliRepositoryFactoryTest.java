package ru.sfedu.horseclub.cli;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.horseclub.Constants;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.model.horses.Horse;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import static org.junit.Assert.assertEquals;

public class DefaultCliRepositoryFactoryTest {
    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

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
        Map<String, String> entries = new HashMap<>();
        entries.put(Constants.WORK_DIR, temporaryFolder.getRoot().toPath().toString());
        entries.put(Constants.DB_PLATFORM, "HSQLDB");
        entries.put(Constants.DB_URL, jdbcUrl);
        entries.put(Constants.DB_USER, "SA");
        entries.put(Constants.DB_PASSWORD, "");
        entries.put(Constants.MONGO_URI, "mongodb://localhost:27017/");
        entries.put(Constants.MONGO_DB_NAME, "horseclub");
        return entries::get;
    }
}
