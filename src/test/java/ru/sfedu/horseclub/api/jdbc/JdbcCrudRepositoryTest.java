package ru.sfedu.horseclub.api.jdbc;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.exception.RepositoryException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.Map;

import static org.junit.Assert.*;

public class JdbcCrudRepositoryTest {
    private static final String URL = "jdbc:hsqldb:mem:repo_test";
    private DbConnectionProvider provider;
    private JdbcCrudRepository<JdbcTestEntity> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, URL, "SA", "");
        repo = new JdbcCrudRepository<>(provider, new JdbcTestEntityMapper());
    }

    @After
    public void tearDown() throws SQLException {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS jdbc_test_entity");
        }
        repo.close();
    }

    // конструктор
    @Test public void testConstructorCreatesTable() throws SQLException {
        try (Connection c = provider.getConnection();
             ResultSet rs = c.getMetaData().getTables(null, null, "JDBC_TEST_ENTITY", null)) {
            assertTrue(rs.next());
        }
    }
    @Test(expected = RepositoryException.class)
    public void testConstructorInvalidColumnType() {
        new JdbcCrudRepository<>(provider, new JdbcTestEntityMapper() {
            @Override public String getTableName() { return "broken_table"; }
            @Override public Map<String, String> getColumns() {
                return Collections.singletonMap("title", "NOT_A_TYPE");
            }
        });
    }

    // create
    @Test public void testCreate() {
        repo.create(new JdbcTestEntity(1L, "a", 1));
        assertTrue(repo.readById(1L).isPresent());
    }
    @Test(expected = RepositoryException.class)
    public void testCreateDuplicateId() {
        repo.create(new JdbcTestEntity(1L, "a", 1));
        repo.create(new JdbcTestEntity(1L, "b", 2));
    }
    @Test(expected = NullPointerException.class)
    public void testCreateNullId() {
        repo.create(new JdbcTestEntity(null, "a", 1));
    }
    @Test(expected = NullPointerException.class)
    public void testCreateNullEntity() {
        repo.create(null);
    }

    // readById
    @Test public void testReadById() {
        repo.create(new JdbcTestEntity(1L, "a", 1));
        assertEquals("a", repo.readById(1L).get().getTitle());
    }
    @Test public void testReadByIdMissing() {
        assertFalse(repo.readById(-1L).isPresent());
    }

    // readAll
    @Test public void testReadAll() {
        repo.create(new JdbcTestEntity(1L, "a", 1));
        repo.create(new JdbcTestEntity(2L, "b", 2));
        assertEquals(2, repo.readAll().size());
    }
    @Test public void testReadAllEmpty() {
        assertTrue(repo.readAll().isEmpty());
    }

    // update
    @Test public void testUpdate() {
        repo.create(new JdbcTestEntity(1L, "a", 1));
        assertTrue(repo.update(new JdbcTestEntity(1L, "changed", 5)));
        assertEquals("changed", repo.readById(1L).get().getTitle());
    }
    @Test public void testUpdateMissing() {
        assertFalse(repo.update(new JdbcTestEntity(-1L, "a", 1)));
    }

    // deleteById
    @Test public void testDeleteById() {
        repo.create(new JdbcTestEntity(1L, "a", 1));
        assertTrue(repo.deleteById(1L));
        assertFalse(repo.readById(1L).isPresent());
    }
    @Test public void testDeleteByIdMissing() {
        assertFalse(repo.deleteById(-1L));
    }

    // close
    @Test(expected = RepositoryException.class)
    public void testCloseBlocksFurtherUse() {
        repo.close();
        repo.readAll();
    }
    @Test public void testCloseTwice() {
        repo.close();
        repo.close();
    }
}