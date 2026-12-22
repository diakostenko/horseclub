package ru.sfedu.horseclub.api.jdbc;

import org.junit.Test;
import ru.sfedu.horseclub.exception.RepositoryException;
import static org.junit.Assert.assertEquals;

public class DbPlatformTest {
    @Test
    public void testFromStringValid() {
        assertEquals(DbPlatform.MYSQL, DbPlatform.fromString("mysql"));
    }
    @Test(expected = RepositoryException.class)
    public void testFromStringUnknown() { DbPlatform.fromString("oracle"); }

    @Test public void testValidateUrlMatching() {
        DbPlatform.HSQLDB.validateUrl("jdbc:hsqldb:mem:x"); // не бросает
    }
    @Test(expected = RepositoryException.class)
    public void testValidateUrlMismatch() { DbPlatform.MYSQL.validateUrl("jdbc:hsqldb:mem:x"); }
}