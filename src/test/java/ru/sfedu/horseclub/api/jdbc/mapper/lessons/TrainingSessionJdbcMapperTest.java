package ru.sfedu.horseclub.api.jdbc.mapper.lessons;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.api.jdbc.JdbcTestSchema;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.lessons.Arena;
import ru.sfedu.horseclub.model.lessons.TrainingSession;
import ru.sfedu.horseclub.model.lessons.TrainingStatus;
import ru.sfedu.horseclub.model.lessons.TrainingType;
import ru.sfedu.horseclub.model.people.Instructor;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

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

    @Test
    public void testParticipantsAreSavedAndReplaced() {
        JdbcTestSchema.insertHorse(provider, 10L);
        JdbcTestSchema.insertHorse(provider, 11L);
        TrainingSession session = sessionWithHorses(10L, 11L);

        repo.create(session);
        assertEquals(Arrays.asList(10L, 11L), participantIds());

        session.setParticipatingHorses(Arrays.asList(horse(11L)));
        repo.update(session);
        assertEquals(Arrays.asList(11L), participantIds());
    }

    @Test
    public void testMissingParticipantRollsBackCreate() {
        assertThrows(RepositoryException.class, () -> repo.create(sessionWithHorses(99L)));

        assertFalse(repo.readById(1L).isPresent());
    }

    private TrainingSession sessionWithHorses(Long... ids) {
        TrainingSession session = new TrainingSession();
        session.setId(1L);
        session.setParticipatingHorses(Arrays.stream(ids).map(this::horse).collect(Collectors.toList()));
        return session;
    }

    private Horse horse(Long id) {
        Horse horse = new Horse();
        horse.setId(id);
        return horse;
    }

    private List<Long> participantIds() {
        return repo.readById(1L).get().getParticipatingHorses().stream()
                .map(Horse::getId)
                .collect(Collectors.toList());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
