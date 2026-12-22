package ru.sfedu.horseclub.api.file;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.LongIdentifiable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public abstract class FileCrudRepository<T extends LongIdentifiable> implements ICrudRepository<T> {
    private static final Logger log = LogManager.getLogger(FileCrudRepository.class);

    protected final Path file;
    protected final Class<T> type;

    protected FileCrudRepository(Path directory, Class<T> type, String extension) {
        Objects.requireNonNull(directory, "directory must not be null");
        this.type = Objects.requireNonNull(type, "type must not be null");
        this.file = directory.resolve(type.getSimpleName() + "." + extension);
    }

    protected void initDataSource() {
        if (Files.exists(file)) {
            return;
        }
        try {
            Files.createDirectories(file.getParent());
        } catch (IOException e) {
            log.error("initDataSource[1]: {}", e.getMessage());
            throw new RepositoryException("Cannot create directory for " + file, e);
        }
        store(List.of());
        log.info("initDataSource[2]: created {}", file);
    }

    protected abstract List<T> load();

    protected abstract void store(List<T> entities);

    protected static ObjectMapper configure(ObjectMapper mapper) {
        return mapper.registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .setSerializationInclusion(JsonInclude.Include.NON_NULL);
    }

    @Override
    public void create(T entity) {
        requireId(entity);
        List<T> entities = load();
        if (entities.stream().anyMatch(e -> e.getId().equals(entity.getId()))) {
            log.error("create[3]: duplicate id={} in {}", entity.getId(), file);
            throw new RepositoryException("Duplicate id " + entity.getId() + " in " + file);
        }
        store(Stream.concat(entities.stream(), Stream.of(entity)).collect(Collectors.toList()));
        log.info("create[4]: {} id={}", type.getSimpleName(), entity.getId());
    }

    @Override
    public Optional<T> readById(Long id) {
        Objects.requireNonNull(id, "id must not be null");
        log.debug("readById[5]: {} id={}", type.getSimpleName(), id);
        return load().stream().filter(e -> e.getId().equals(id)).findFirst();
    }

    @Override
    public List<T> readAll() {
        List<T> entities = load();
        log.debug("readAll[6]: {} rows={}", type.getSimpleName(), entities.size());
        return entities;
    }

    @Override
    public boolean update(T entity) {
        requireId(entity);
        List<T> entities = load();
        boolean found = entities.stream().anyMatch(e -> e.getId().equals(entity.getId()));
        if (found) {
            store(entities.stream()
                    .map(e -> e.getId().equals(entity.getId()) ? entity : e)
                    .collect(Collectors.toList()));
        }
        log.info("update[7]: {} id={} updated={}", type.getSimpleName(), entity.getId(), found);
        return found;
    }

    @Override
    public boolean deleteById(Long id) {
        Objects.requireNonNull(id, "id must not be null");
        List<T> entities = load();
        boolean removed = entities.removeIf(e -> e.getId().equals(id));
        if (removed) {
            store(entities);
        }
        log.info("deleteById[8]: {} id={} deleted={}", type.getSimpleName(), id, removed);
        return removed;
    }

    @Override
    public void close() {
        log.debug("close[9]: {}", file);
    }

    private void requireId(T entity) {
        Objects.requireNonNull(entity, "entity must not be null");
        Objects.requireNonNull(entity.getId(), "entity id must not be null");
    }
}