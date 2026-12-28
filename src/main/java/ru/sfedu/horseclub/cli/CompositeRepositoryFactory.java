package ru.sfedu.horseclub.cli;

import ru.sfedu.horseclub.api.CompositeCrudRepository;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.api.IHistoryRepository;
import ru.sfedu.horseclub.model.LongIdentifiable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public class CompositeRepositoryFactory implements CliRepositoryFactory {
    private final CliRepositoryFactory delegate;

    public CompositeRepositoryFactory(Function<String, String> configuration) {
        this(new DefaultCliRepositoryFactory(configuration));
    }

    public CompositeRepositoryFactory(CliRepositoryFactory delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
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
            ICrudRepository<T> mongo = createTarget(CliProvider.MONGO, entityType, created);
            return new CompositeCrudRepository<>(jdbc, xml, Arrays.asList(csv, mongo));
        } catch (RuntimeException failure) {
            closeCreated(created, failure);
            throw failure;
        }
    }

    @Override
    public IHistoryRepository createHistoryRepository() {
        return delegate.createHistoryRepository();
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
