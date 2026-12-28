package ru.sfedu.horseclub.api;

import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.LongIdentifiable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class CompositeCrudRepository<T extends LongIdentifiable> implements ICrudRepository<T> {
    private final ICrudRepository<T> xmlRepository;
    private final List<ICrudRepository<T>> repositories;

    public CompositeCrudRepository(
            ICrudRepository<T> jdbcRepository,
            ICrudRepository<T> xmlRepository,
            List<ICrudRepository<T>> additionalRepositories) {
        Objects.requireNonNull(jdbcRepository, "jdbcRepository must not be null");
        this.xmlRepository = Objects.requireNonNull(xmlRepository, "xmlRepository must not be null");
        Objects.requireNonNull(additionalRepositories, "additionalRepositories must not be null");

        List<ICrudRepository<T>> targets = new ArrayList<>();
        targets.add(jdbcRepository);
        targets.add(this.xmlRepository);
        for (ICrudRepository<T> repository : additionalRepositories) {
            targets.add(Objects.requireNonNull(repository, "repository must not be null"));
        }
        repositories = Collections.unmodifiableList(targets);
    }

    @Override
    public void create(T entity) {
        Objects.requireNonNull(entity, "entity must not be null");
        Objects.requireNonNull(entity.getId(), "entity id must not be null");
        List<ICrudRepository<T>> created = new ArrayList<>();
        try {
            for (ICrudRepository<T> repository : repositories) {
                repository.create(entity);
                created.add(repository);
            }
        } catch (RuntimeException failure) {
            rollbackCreate(created, entity.getId(), failure);
            throw failure;
        }
    }

    @Override
    public Optional<T> readById(Long id) {
        return xmlRepository.readById(id);
    }

    @Override
    public List<T> readAll() {
        return xmlRepository.readAll();
    }

    @Override
    public boolean update(T entity) {
        Objects.requireNonNull(entity, "entity must not be null");
        Long id = Objects.requireNonNull(entity.getId(), "entity id must not be null");
        Optional<T> xmlEntity = xmlRepository.readById(id);
        if (!xmlEntity.isPresent()) {
            return false;
        }

        List<T> previousValues = new ArrayList<>(repositories.size());
        for (ICrudRepository<T> repository : repositories) {
            Optional<T> previous = repository == xmlRepository ? xmlEntity : repository.readById(id);
            previousValues.add(previous.orElse(null));
        }

        List<Integer> attempted = new ArrayList<>();
        for (int i = 0; i < repositories.size(); i++) {
            RuntimeException failure = null;
            try {
                T previous = previousValues.get(i);
                if (previous == null) {
                    repositories.get(i).create(entity);
                } else if (!repositories.get(i).update(entity)) {
                    failure = new RepositoryException(
                            "Update failed for entity id=" + id + " in a composite repository");
                } else {
                    attempted.add(i);
                }
                if (previous == null) {
                    attempted.add(i);
                }
            } catch (RuntimeException operationFailure) {
                restore(attempted, previousValues, id, operationFailure);
                throw operationFailure;
            }
            if (failure != null) {
                restore(attempted, previousValues, id, failure);
                if (failure.getSuppressed().length > 0) {
                    throw failure;
                }
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean deleteById(Long id) {
        Objects.requireNonNull(id, "id must not be null");
        Optional<T> xmlEntity = xmlRepository.readById(id);
        if (!xmlEntity.isPresent()) {
            return false;
        }

        List<T> previousValues = new ArrayList<>(repositories.size());
        for (ICrudRepository<T> repository : repositories) {
            Optional<T> previous = repository == xmlRepository ? xmlEntity : repository.readById(id);
            previousValues.add(previous.orElse(null));
        }

        List<Integer> attempted = new ArrayList<>();
        for (int i = 0; i < repositories.size(); i++) {
            if (previousValues.get(i) == null) {
                continue;
            }
            RuntimeException failure = null;
            try {
                if (!repositories.get(i).deleteById(id)) {
                    failure = new RepositoryException(
                            "Delete failed for entity id=" + id + " in a composite repository");
                } else {
                    attempted.add(i);
                }
            } catch (RuntimeException operationFailure) {
                restore(attempted, previousValues, id, operationFailure);
                throw operationFailure;
            }
            if (failure != null) {
                restore(attempted, previousValues, id, failure);
                if (failure.getSuppressed().length > 0) {
                    throw failure;
                }
                return false;
            }
        }
        return true;
    }

    @Override
    public void close() {
        RuntimeException failure = null;
        for (ICrudRepository<T> repository : repositories) {
            try {
                repository.close();
            } catch (RuntimeException closeFailure) {
                if (failure == null) {
                    failure = new RepositoryException("Failed to close composite repositories", closeFailure);
                } else {
                    failure.addSuppressed(closeFailure);
                }
            }
        }
        if (failure != null) {
            throw failure;
        }
    }

    private void rollbackCreate(List<ICrudRepository<T>> created, Long id, RuntimeException failure) {
        for (int i = created.size() - 1; i >= 0; i--) {
            try {
                if (!created.get(i).deleteById(id)) {
                    failure.addSuppressed(new RepositoryException(
                            "Create rollback did not remove entity id=" + id));
                }
            } catch (RuntimeException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
        }
    }

    private void restore(List<Integer> attempted, List<T> previousValues, Long id, RuntimeException failure) {
        for (int i = attempted.size() - 1; i >= 0; i--) {
            int repositoryIndex = attempted.get(i);
            try {
                ICrudRepository<T> repository = repositories.get(repositoryIndex);
                T previous = previousValues.get(repositoryIndex);
                if (previous == null) {
                    if (!repository.deleteById(id)) {
                        failure.addSuppressed(new RepositoryException(
                                "Update rollback did not remove entity id=" + id + " created in a missing store"));
                    }
                } else if (!repository.update(previous)) {
                    repository.create(previous);
                }
            } catch (RuntimeException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
        }
    }
}
