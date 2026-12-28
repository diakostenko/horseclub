package ru.sfedu.horseclub.cli;

import org.junit.Test;
import ru.sfedu.horseclub.Constants;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.api.IHistoryRepository;
import ru.sfedu.horseclub.api.CompositeCrudRepository;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.LongIdentifiable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CompositeRepositoryFactoryTest {
    @Test
    public void includesMongoWhenConnectionCheckSucceeds() {
        List<CliProvider> providers = new ArrayList<>();
        List<String> checkedUris = new ArrayList<>();
        CompositeRepositoryFactory factory = factory(providers, checkedUris::add);

        ICrudRepository<TestEntity> repository = factory.create(CliProvider.CSV, TestEntity.class);
        factory.create(CliProvider.CSV, TestEntity.class);

        assertEquals(Arrays.asList(
                CliProvider.JDBC, CliProvider.XML, CliProvider.CSV, CliProvider.MONGO,
                CliProvider.JDBC, CliProvider.XML, CliProvider.CSV, CliProvider.MONGO), providers);
        assertEquals(Arrays.asList("mongodb://localhost:27017/?serverSelectionTimeoutMS=2000"), checkedUris);
        assertTrue(repository instanceof CompositeCrudRepository);
    }

    @Test
    public void continuesWithoutMongoWhenConnectionCheckFails() {
        List<CliProvider> providers = new ArrayList<>();
        List<String> checkedUris = new ArrayList<>();
        CompositeRepositoryFactory factory = factory(providers, uri -> {
            checkedUris.add(uri);
            throw new RepositoryException("MongoDB is unavailable");
        });

        ICrudRepository<TestEntity> repository = factory.create(CliProvider.CSV, TestEntity.class);
        factory.create(CliProvider.CSV, TestEntity.class);

        assertEquals(Arrays.asList(
                CliProvider.JDBC, CliProvider.XML, CliProvider.CSV,
                CliProvider.JDBC, CliProvider.XML, CliProvider.CSV), providers);
        assertEquals(Arrays.asList("mongodb://localhost:27017/?serverSelectionTimeoutMS=2000"), checkedUris);
        assertTrue(repository instanceof CompositeCrudRepository);
    }

    private CompositeRepositoryFactory factory(List<CliProvider> providers, Consumer<String> connectionCheck) {
        CliRepositoryFactory delegate = new CliRepositoryFactory() {
            @Override
            public <T extends LongIdentifiable> ICrudRepository<T> create(
                    CliProvider provider,
                    Class<T> entityType) {
                providers.add(provider);
                return new EmptyRepository<>();
            }

            @Override
            public IHistoryRepository createHistoryRepository() {
                return null;
            }
        };
        return new CompositeRepositoryFactory(delegate,
                key -> Constants.MONGO_URI.equals(key)
                        ? "mongodb://localhost:27017/?serverSelectionTimeoutMS=2000" : null,
                connectionCheck);
    }

    private static final class TestEntity implements LongIdentifiable {
        @Override
        public Long getId() {
            return 1L;
        }
    }

    private static final class EmptyRepository<T extends LongIdentifiable> implements ICrudRepository<T> {
        @Override
        public void create(T entity) {
        }

        @Override
        public Optional<T> readById(Long id) {
            return Optional.empty();
        }

        @Override
        public List<T> readAll() {
            return new ArrayList<>();
        }

        @Override
        public boolean update(T entity) {
            return false;
        }

        @Override
        public boolean deleteById(Long id) {
            return false;
        }

        @Override
        public void close() {
        }
    }
}
