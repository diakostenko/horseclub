package ru.sfedu.horseclub.api.jdbc;

import org.junit.Test;
import ru.sfedu.horseclub.Constants;
import ru.sfedu.horseclub.exception.RepositoryException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import static org.junit.Assert.*;


public class DbConnectionProviderTest {
    private static final String MEM_URL = "jdbc:hsqldb:mem:provider_test";

    private DbConnectionProvider hsqldb(String url) {
        return new DbConnectionProvider(DbPlatform.HSQLDB, url, "SA", "");
    }

    private Map<String, String> config(String platform, String url) {
        Map<String, String> m = new HashMap<>();
        m.put(Constants.DB_PLATFORM, platform);
        m.put(Constants.DB_URL, url);
        m.put(Constants.DB_USER, "SA");
        m.put(Constants.DB_PASSWORD, "");
        return m;
    }

    @Test
    public void testConstructor() {
        assertNotNull(hsqldb(MEM_URL));
    }
    @Test(expected = RepositoryException.class)
    public void testConstructorUrlMismatch() {
        new DbConnectionProvider(DbPlatform.MYSQL, MEM_URL, "u", "p");
    }

    @Test public void testGetConnection() throws SQLException {
        try (Connection c = hsqldb(MEM_URL).getConnection()) {
            assertTrue(c.isValid(1));
        }
    }
    @Test(expected = RepositoryException.class)
    public void testGetConnectionUnreachable() {
        hsqldb("jdbc:hsqldb:hsql://localhost:1/none").getConnection(); // порт 1: никто не слушает
    }

    @Test public void testGetPlatform() {
        assertEquals(DbPlatform.HSQLDB, hsqldb(MEM_URL).getPlatform());
    }
    @Test public void testGetPlatformNotOther() {
        assertNotEquals(DbPlatform.MYSQL, hsqldb(MEM_URL).getPlatform());
    }

    @Test public void testFromConfiguration() {
        Map<String, String> m = config("HSQLDB", MEM_URL);
        assertEquals(DbPlatform.HSQLDB, DbConnectionProvider.fromConfiguration(m::get).getPlatform());
    }
    @Test(expected = RepositoryException.class)
    public void testFromConfigurationUnknownPlatform() {
        DbConnectionProvider.fromConfiguration(config("ORACLE", MEM_URL)::get);
    }
}