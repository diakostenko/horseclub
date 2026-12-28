package ru.sfedu.horseclub.cli;

import com.mongodb.ConnectionString;
import com.mongodb.MongoException;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bson.Document;
import ru.sfedu.horseclub.Constants;
import ru.sfedu.horseclub.api.CompositeCrudRepository;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.api.IHistoryRepository;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.LongIdentifiable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

public class CompositeRepositoryFactory implements CliRepositoryFactory {
    private static final Logger log = LogManager.getLogger(CompositeRepositoryFactory.class);

    private final CliRepositoryFactory delegate;
    private final Function<String, String> configuration;
    private final Consumer<String> mongoConnectionCheck;
    private volatile Boolean mongoAvailable;

    public CompositeRepositoryFactory(Function<String, String> configuration) {
        this(new DefaultCliRepositoryFactory(configuration), configuration,
                CompositeRepositoryFactory::checkMongoConnection);
    }

    CompositeRepositoryFactory(
            CliRepositoryFactory delegate,
            Function<String, String> configuration,
            Consumer<String> mongoConnectionCheck) {
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
        this.configuration = Objects.requireNonNull(configuration, "configuration must not be null");
        this.mongoConnectionCheck =
                Objects.requireNonNull(mongoConnectionCheck, "mongoConnectionCheck must not be null");
    }

    @Override
    public <T extends LongIdentifiable> ICrudRepository<T> create(CliProvider provider, Class<T> entityType) {
        Objects.requireNonNull(provider, "provider must not be null");
        Objects.requireNonNull(entityType, "entityType must not be null");

        // The provider argument is retained for interface compatibility; this factory always composes all backends.
        List<ICrudRepository<T>> created = new ArrayList<>();
        try {
            ICrudRepository<T> jdbc = createTarget(CliProvider.JDBC, entityType, created);
            ICrudRepository<T> xml = createTarget(CliProvider.XML, entityType, created);
            ICrudRepository<T> csv = createTarget(CliProvider.CSV, entityType, created);
            List<ICrudRepository<T>> additional = new ArrayList<>();
            additional.add(csv);

            String mongoUri = Objects.requireNonNull(
                    configuration.apply(Constants.MONGO_URI), "MongoDB URI must not be null");
            if (isMongoAvailable(mongoUri)) {
                additional.add(createTarget(CliProvider.MONGO, entityType, created));
            }
            return new CompositeCrudRepository<>(jdbc, xml, additional);
        } catch (RuntimeException failure) {
            closeCreated(created, failure);
            throw failure;
        }
    }

    @Override
    public IHistoryRepository createHistoryRepository() {
        return delegate.createHistoryRepository();
    }

    private boolean isMongoAvailable(String mongoUri) {
        Boolean available = mongoAvailable;
        if (available == null) {
            synchronized (this) {
                available = mongoAvailable;
                if (available == null) {
                    try {
                        mongoConnectionCheck.accept(mongoUri);
                        available = true;
                    } catch (RepositoryException unavailable) {
                        log.warn("MongoDB unavailable; continuing without MongoDB");
                        log.debug("MongoDB availability check failed", unavailable);
                        available = false;
                    }
                    mongoAvailable = available;
                }
            }
        }
        return available;
    }

    private static void checkMongoConnection(String uri) {
        ConnectionString connectionString = new ConnectionString(uri);
        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(connectionString)
                .build();
        try (MongoClient client = MongoClients.create(settings)) {
            client.getDatabase("admin").runCommand(new Document("ping", 1));
        } catch (MongoException e) {
            throw new RepositoryException("MongoDB is unavailable", e);
        }
    }

    private <T extends LongIdentifiable> ICrudRepository<T> createTarget(
            CliProvider provider,
            Class<T> entityType,
            List<ICrudRepository<T>> created) {
        ICrudRepository<T> repository = Objects.requireNonNull(
                delegate.create(provider, entityType),
                "repository factory returned null for " + provider);
        created.add(repository);
        return repository;
    }

    private <T extends LongIdentifiable> void closeCreated(
            List<ICrudRepository<T>> created,
            RuntimeException failure) {
        for (int i = created.size() - 1; i >= 0; i--) {
            try {
                created.get(i).close();
            } catch (RuntimeException closeFailure) {
                failure.addSuppressed(closeFailure);
            }
        }
    }
}
