package ru.sfedu.horseclub.api.jdbc;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.Constants;
import ru.sfedu.horseclub.exception.RepositoryException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.function.Function;

public class DbConnectionProvider {
    private static final Logger log = LogManager.getLogger(DbConnectionProvider.class);

    private final DbPlatform platform;
    private final String url;
    private final String user;
    private final String password;

    public DbConnectionProvider(DbPlatform platform, String url, String user, String password) {
        platform.validateUrl(url);
        this.platform = platform;
        this.url = url;
        this.user = user;
        this.password = password;
        log.debug("DbConnectionProvider[0]: platform={}, url={}", platform, url);
    }

    public static DbConnectionProvider fromConfiguration(Function<String, String> entries) {
        return new DbConnectionProvider(
                DbPlatform.fromString(entries.apply(Constants.DB_PLATFORM)),
                entries.apply(Constants.DB_URL),
                entries.apply(Constants.DB_USER),
                entries.apply(Constants.DB_PASSWORD));
    }

    public Connection getConnection() {
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            log.error("getConnection[1]: cannot connect to {}: {}", url, e.getMessage());
            throw new RepositoryException("Cannot connect to " + url, e);
        }
    }

    public DbPlatform getPlatform() { return platform; }
}