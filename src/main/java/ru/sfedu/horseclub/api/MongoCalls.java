package ru.sfedu.horseclub.api;

import com.mongodb.MongoException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.exception.RepositoryException;

import java.util.function.Supplier;

/**
 * Выполняет обращение к MongoDB и переводит ошибки драйвера в RepositoryException.
 */
final class MongoCalls {
    private static final Logger log = LogManager.getLogger(MongoCalls.class);

    private MongoCalls() {
    }

    static <R> R execute(String errorMessage, Supplier<R> call) {
        try {
            return call.get();
        } catch (MongoException e) {
            log.error("execute[1]: {}: {}", errorMessage, e.getMessage());
            throw new RepositoryException(errorMessage, e);
        }
    }
}
