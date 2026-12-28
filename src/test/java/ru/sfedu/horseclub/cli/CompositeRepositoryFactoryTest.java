package ru.sfedu.horseclub.cli;

import org.junit.Test;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.api.IHistoryRepository;
import ru.sfedu.horseclub.model.LongIdentifiable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CompositeRepositoryFactoryTest {
    @Test
    public void createsRepositoriesForAllProvidersInOrder() {
        List<CliProvider> providers = new ArrayList<>();
        CompositeRepositoryFactory factory = new CompositeRepositoryFactory(new CliRepositoryFactory() {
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
        });

        ICrudRepository<TestEntity> repository = factory.create(CliProvider.CSV, TestEntity.class);

        assertEquals(Arrays.asList(CliProvider.JDBC, CliProvider.XML, CliProvider.CSV, CliProvider.MONGO), providers);
        assertTrue(repository instanceof ru.sfedu.horseclub.api.CompositeCrudRepository);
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
