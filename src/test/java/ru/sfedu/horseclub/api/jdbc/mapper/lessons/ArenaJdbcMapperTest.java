package ru.sfedu.horseclub.api.jdbc.mapper.lessons;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.model.lessons.Arena;
import ru.sfedu.horseclub.model.lessons.ArenaStatus;
import ru.sfedu.horseclub.model.lessons.ArenaType;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.Assert.assertEquals;

public class ArenaJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<Arena> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:arena_test", "SA", "");
        repo = new JdbcCrudRepository<>(provider, new ArenaJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS arena");
        }
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        Arena arena = new Arena();
        arena.setId(1L);
        arena.setName("Main arena");
        arena.setArenaType(ArenaType.INDOOR);
        arena.setSurface("Sand");
        arena.setLengthMeters(60.0);
        arena.setWidthMeters(20.0);
        arena.setCovered(true);
        arena.setStatus(ArenaStatus.AVAILABLE);
        arena.setLightingAvailable(true);

        repo.create(arena);
        Arena loaded = repo.readById(1L).get();
        assertEquals(arena.getId(), loaded.getId());
        assertEquals(arena.getName(), loaded.getName());
        assertEquals(arena.getArenaType(), loaded.getArenaType());
        assertEquals(arena.getSurface(), loaded.getSurface());
        assertEquals(arena.getLengthMeters(), loaded.getLengthMeters());
        assertEquals(arena.getWidthMeters(), loaded.getWidthMeters());
        assertEquals(arena.isCovered(), loaded.isCovered());
        assertEquals(arena.getStatus(), loaded.getStatus());
        assertEquals(arena.isLightingAvailable(), loaded.isLightingAvailable());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
