package ru.sfedu.horseclub.api.lessons;

import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.lessons.TrainingSession;
import ru.sfedu.horseclub.model.lessons.TrainingStatus;
import ru.sfedu.horseclub.model.people.Instructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class TrainingResourceAvailabilityServiceTest {
    private static final Long INSTRUCTOR_ID = 10L;
    private static final Long HORSE_ID = 20L;
    private static final LocalDateTime REQUEST_START = LocalDateTime.of(2026, 6, 15, 10, 0);
    private static final LocalDateTime REQUEST_END = LocalDateTime.of(2026, 6, 15, 11, 0);

    private final TestRepository<TrainingSession> sessions = new TestRepository<>();
    private TrainingResourceAvailabilityService service;

    @Before
    public void setUp() {
        service = new TrainingResourceAvailabilityService(sessions);
    }

    @Test
    public void testInstructorAvailableWhenNoConflict() {
        assertTrue(service.isInstructorAvailable(INSTRUCTOR_ID, REQUEST_START, REQUEST_END));
    }

    @Test
    public void testInstructorUnavailableWhenSessionOverlaps() {
        sessions.create(session(1L, INSTRUCTOR_ID, HORSE_ID, REQUEST_START.plusMinutes(30),
                REQUEST_END.plusMinutes(30), TrainingStatus.SCHEDULED));

        assertFalse(service.isInstructorAvailable(INSTRUCTOR_ID, REQUEST_START, REQUEST_END));
    }

    @Test
    public void testAvailabilityCanExcludeTheSessionBeingBooked() {
        sessions.create(session(1L, INSTRUCTOR_ID, HORSE_ID, REQUEST_START,
                REQUEST_END, TrainingStatus.SCHEDULED));

        assertTrue(service.isInstructorAvailable(INSTRUCTOR_ID, REQUEST_START, REQUEST_END, 1L));
        assertTrue(service.isHorseAvailable(HORSE_ID, REQUEST_START, REQUEST_END, 1L));
    }

    @Test
    public void testInstructorAvailableWhenOnlyCancelledSessionOverlaps() {
        sessions.create(session(1L, INSTRUCTOR_ID, HORSE_ID, REQUEST_START,
                REQUEST_END, TrainingStatus.CANCELLED));

        assertTrue(service.isInstructorAvailable(INSTRUCTOR_ID, REQUEST_START, REQUEST_END));
    }

    @Test
    public void testInstructorAvailableWhenSessionsTouchAtBoundary() {
        sessions.create(session(1L, INSTRUCTOR_ID, HORSE_ID, REQUEST_START.minusHours(1),
                REQUEST_START, TrainingStatus.SCHEDULED));

        assertTrue(service.isInstructorAvailable(INSTRUCTOR_ID, REQUEST_START, REQUEST_END));
    }

    @Test
    public void testHorseAvailableWhenNoConflict() {
        assertTrue(service.isHorseAvailable(HORSE_ID, REQUEST_START, REQUEST_END));
    }

    @Test
    public void testHorseUnavailableWhenSessionOverlaps() {
        sessions.create(session(1L, INSTRUCTOR_ID, HORSE_ID, REQUEST_START.minusMinutes(30),
                REQUEST_START.plusMinutes(30), TrainingStatus.IN_PROGRESS));

        assertFalse(service.isHorseAvailable(HORSE_ID, REQUEST_START, REQUEST_END));
    }

    @Test
    public void testHorseAvailableWhenOnlyCancelledSessionOverlaps() {
        sessions.create(session(1L, INSTRUCTOR_ID, HORSE_ID, REQUEST_START,
                REQUEST_END, TrainingStatus.CANCELLED));

        assertTrue(service.isHorseAvailable(HORSE_ID, REQUEST_START, REQUEST_END));
    }

    @Test
    public void testHorseAvailableWhenSessionsTouchAtBoundary() {
        sessions.create(session(1L, INSTRUCTOR_ID, HORSE_ID, REQUEST_END,
                REQUEST_END.plusHours(1), TrainingStatus.SCHEDULED));

        assertTrue(service.isHorseAvailable(HORSE_ID, REQUEST_START, REQUEST_END));
    }

    @Test
    public void testInstructorAvailabilityRejectsSessionWithoutCompleteInterval() {
        sessions.create(session(1L, INSTRUCTOR_ID, HORSE_ID, null,
                REQUEST_END, TrainingStatus.SCHEDULED));

        assertThrows(IllegalStateException.class,
                () -> service.isInstructorAvailable(INSTRUCTOR_ID, REQUEST_START, REQUEST_END));
    }

    @Test
    public void testHorseAvailabilityRejectsSessionWithoutCompleteInterval() {
        sessions.create(session(1L, INSTRUCTOR_ID, HORSE_ID, REQUEST_START,
                null, TrainingStatus.SCHEDULED));

        assertThrows(IllegalStateException.class,
                () -> service.isHorseAvailable(HORSE_ID, REQUEST_START, REQUEST_END));
    }

    @Test(expected = NullPointerException.class)
    public void testInstructorAvailabilityRejectsNullId() {
        service.isInstructorAvailable(null, REQUEST_START, REQUEST_END);
    }

    @Test(expected = NullPointerException.class)
    public void testHorseAvailabilityRejectsNullId() {
        service.isHorseAvailable(null, REQUEST_START, REQUEST_END);
    }

    @Test
    public void testInstructorAvailabilityRejectsInvalidInterval() {
        assertThrows(IllegalArgumentException.class,
                () -> service.isInstructorAvailable(INSTRUCTOR_ID, REQUEST_END, REQUEST_START));
    }

    @Test
    public void testHorseAvailabilityRejectsInvalidInterval() {
        assertThrows(IllegalArgumentException.class,
                () -> service.isHorseAvailable(HORSE_ID, REQUEST_END, REQUEST_START));
    }

    @Test(expected = NullPointerException.class)
    public void testConstructorRejectsNullRepository() {
        new TrainingResourceAvailabilityService(null);
    }

    @Test
    public void testInstructorAvailabilityPropagatesRepositoryFailure() {
        sessions.failReadAll = true;

        assertThrows(RepositoryException.class,
                () -> service.isInstructorAvailable(INSTRUCTOR_ID, REQUEST_START, REQUEST_END));
    }

    @Test
    public void testHorseAvailabilityPropagatesRepositoryFailure() {
        sessions.failReadAll = true;

        assertThrows(RepositoryException.class,
                () -> service.isHorseAvailable(HORSE_ID, REQUEST_START, REQUEST_END));
    }

    private TrainingSession session(Long id,
                                    Long instructorId,
                                    Long horseId,
                                    LocalDateTime startAt,
                                    LocalDateTime endAt,
                                    TrainingStatus status) {
        TrainingSession session = new TrainingSession();
        session.setId(id);
        session.setStartAt(startAt);
        session.setEndAt(endAt);
        session.setStatus(status);
        Instructor instructor = new Instructor();
        instructor.setId(instructorId);
        session.setInstructor(instructor);
        Horse horse = new Horse();
        horse.setId(horseId);
        session.setParticipatingHorses(List.of(horse));
        return session;
    }

    private static class TestRepository<T extends LongIdentifiable> implements ICrudRepository<T> {
        private final List<T> entities = new ArrayList<>();
        private boolean failReadAll;

        @Override
        public void create(T entity) {
            entities.add(entity);
        }

        @Override
        public Optional<T> readById(Long id) {
            return entities.stream().filter(entity -> entity.getId().equals(id)).findFirst();
        }

        @Override
        public List<T> readAll() {
            if (failReadAll) {
                throw new RepositoryException("test repository failure");
            }
            return new ArrayList<>(entities);
        }

        @Override
        public boolean update(T entity) {
            for (int i = 0; i < entities.size(); i++) {
                if (entities.get(i).getId().equals(entity.getId())) {
                    entities.set(i, entity);
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean deleteById(Long id) {
            return entities.removeIf(entity -> entity.getId().equals(id));
        }

        @Override
        public void close() {
        }
    }
}
