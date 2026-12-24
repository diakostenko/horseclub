package ru.sfedu.horseclub.api.jdbc.mapper.lessons;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.api.jdbc.JdbcTestSchema;
import ru.sfedu.horseclub.model.lessons.Arena;
import ru.sfedu.horseclub.model.lessons.TrainingSession;
import ru.sfedu.horseclub.model.lessons.TrainingStatus;
import ru.sfedu.horseclub.model.lessons.TrainingType;
import ru.sfedu.horseclub.model.people.Instructor;

import java.sql.SQLException;
import java.time.LocalDateTime;

import static org.junit.Assert.assertEquals;

public class TrainingSessionJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<TrainingSession> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:training_session_test", "SA", "");
        JdbcTestSchema.createTables(provider);
        JdbcTestSchema.insertRow(provider, "instructor", 2L);
        JdbcTestSchema.insertRow(provider, "arena", 3L);
        JdbcTestSchema.insertRow(provider, "training_type", 4L);
        repo = new JdbcCrudRepository<>(provider, new TrainingSessionJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        JdbcTestSchema.dropTables(provider);
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        TrainingSession session = new TrainingSession();
        session.setId(1L);
        session.setStartAt(LocalDateTime.of(2024, 5, 1, 10, 0));
        session.setEndAt(LocalDateTime.of(2024, 5, 1, 11, 0));
        session.setStatus(TrainingStatus.SCHEDULED);
        session.setMaxParticipants(8);
        session.setSessionObjective("Balance");
        session.setInstructorNotes("Warm up first");
        Instructor instructor = new Instructor();
        instructor.setId(2L);
        session.setInstructor(instructor);
        Arena arena = new Arena();
        arena.setId(3L);
        session.setArena(arena);
        TrainingType type = new TrainingType();
        type.setId(4L);
        session.setTrainingType(type);

        repo.create(session);
        TrainingSession loaded = repo.readById(1L).get();
        assertEquals(session.getId(), loaded.getId());
        assertEquals(session.getStartAt(), loaded.getStartAt());
        assertEquals(session.getEndAt(), loaded.getEndAt());
        assertEquals(session.getStatus(), loaded.getStatus());
        assertEquals(session.getMaxParticipants(), loaded.getMaxParticipants());
        assertEquals(session.getSessionObjective(), loaded.getSessionObjective());
        assertEquals(session.getInstructorNotes(), loaded.getInstructorNotes());
        assertEquals(session.getInstructor().getId(), loaded.getInstructor().getId());
        assertEquals(session.getArena().getId(), loaded.getArena().getId());
        assertEquals(session.getTrainingType().getId(), loaded.getTrainingType().getId());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
