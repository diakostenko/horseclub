package ru.sfedu.horseclub.api.jdbc.mapper.lessons;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.model.lessons.Arena;
import ru.sfedu.horseclub.model.lessons.ArenaSchedule;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.Assert.assertEquals;

public class ArenaScheduleJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<ArenaSchedule> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:arena_schedule_test", "SA", "");
        repo = new JdbcCrudRepository<>(provider, new ArenaScheduleJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS arena_schedule");
        }
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        ArenaSchedule schedule = new ArenaSchedule();
        schedule.setId(1L);
        schedule.setDayOfWeek(DayOfWeek.MONDAY);
        schedule.setStartTime(LocalTime.of(9, 0));
        schedule.setEndTime(LocalTime.of(10, 0));
        schedule.setValidFrom(LocalDate.of(2024, 1, 1));
        schedule.setValidUntil(LocalDate.of(2024, 12, 31));
        schedule.setNotes("Weekly maintenance");
        Arena arena = new Arena();
        arena.setId(7L);
        schedule.setArena(arena);

        repo.create(schedule);
        ArenaSchedule loaded = repo.readById(1L).get();
        assertEquals(schedule.getId(), loaded.getId());
        assertEquals(schedule.getDayOfWeek(), loaded.getDayOfWeek());
        assertEquals(schedule.getStartTime(), loaded.getStartTime());
        assertEquals(schedule.getEndTime(), loaded.getEndTime());
        assertEquals(schedule.getValidFrom(), loaded.getValidFrom());
        assertEquals(schedule.getValidUntil(), loaded.getValidUntil());
        assertEquals(schedule.getNotes(), loaded.getNotes());
        assertEquals(schedule.getArena().getId(), loaded.getArena().getId());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
