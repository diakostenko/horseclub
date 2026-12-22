package ru.sfedu.horseclub.api.file;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.LongIdentifiable;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Objects;
import java.util.function.Function;

public final class FileChecker {
    private static final Logger log = LogManager.getLogger(FileChecker.class);

    private FileChecker() {
    }

    public static void uploadFile(String fileName) {
        Objects.requireNonNull(fileName, "fileName must not be null");
        try (FileInputStream stream = new FileInputStream(fileName)) {
            log.info("uploadFile[1]: opened {}", fileName);
        } catch (IOException e) {
            log.error("uploadFile[2]: {}", e.getMessage());
            throw new RepositoryException("Cannot open file " + fileName, e);
        } finally {
            log.debug("uploadFile[3]: check finished for {}", fileName);
        }
    }

    public static <T extends LongIdentifiable> void checkRecordCount(ICrudRepository<T> repository,
                                                                     int expectedCount) {
        Objects.requireNonNull(repository, "repository must not be null");
        int actualCount = repository.readAll().size();
        log.debug("checkRecordCount[4]: expected={} actual={}", expectedCount, actualCount);
        if (actualCount != expectedCount) {
            log.error("checkRecordCount[5]: expected={} actual={}", expectedCount, actualCount);
            throw new RepositoryException("Expected " + expectedCount + " records, found " + actualCount);
        }
    }

    public static <T extends LongIdentifiable, V> void checkRecordValue(ICrudRepository<T> repository,
                                                                        Long id,
                                                                        Function<T, V> field,
                                                                        V expected) {
        Objects.requireNonNull(repository, "repository must not be null");
        Objects.requireNonNull(field, "field must not be null");
        T record = repository.readById(id).orElseThrow(() -> {
            log.error("checkRecordValue[6]: no record id={}", id);
            return new RepositoryException("No record with id " + id);
        });
        V actual = field.apply(record);
        log.debug("checkRecordValue[7]: id={} expected={} actual={}", id, expected, actual);
        if (!Objects.equals(expected, actual)) {
            log.error("checkRecordValue[8]: id={} expected={} actual={}", id, expected, actual);
            throw new RepositoryException("Record " + id + ": expected " + expected + ", found " + actual);
        }
    }
}