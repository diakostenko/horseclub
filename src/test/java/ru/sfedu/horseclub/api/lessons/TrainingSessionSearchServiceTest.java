package ru.sfedu.horseclub.api.lessons;

import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.lessons.Booking;
import ru.sfedu.horseclub.model.lessons.BookingStatus;
import ru.sfedu.horseclub.model.lessons.TrainingSession;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.people.Instructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class TrainingSessionSearchServiceTest {
    private static final LocalDate DAY = LocalDate.of(2026, 6, 15);

    private final TestRepository<TrainingSession> sessions = new TestRepository<>();
    private final TestRepository<Booking> bookings = new TestRepository<>();
    private TrainingSessionSearchService service;

    @Before
    public void setUp() {
        service = new TrainingSessionSearchService(sessions, bookings);
        sessions.create(session(1L, DAY, 10L, 20L));
        sessions.create(session(2L, DAY.plusDays(1), 11L, 21L));
        sessions.create(session(3L, DAY, 10L, 20L));
        bookings.create(booking(1L, 30L, 1L, BookingStatus.CONFIRMED));
        bookings.create(booking(2L, 31L, 2L, BookingStatus.CONFIRMED));
        bookings.create(booking(3L, 30L, 3L, BookingStatus.CANCELLED));
    }

    @Test
    public void testSearchByDate() {
        assertEquals(List.of(1L, 3L), sessionIds(search(criteria(DAY, null, null, null))));
    }

    @Test
    public void testSearchByDateNoMatch() {
        assertEquals(List.of(), sessionIds(search(criteria(DAY.plusDays(2), null, null, null))));
    }

    @Test
    public void testSearchByInstructor() {
        assertEquals(List.of(1L, 3L), sessionIds(search(criteria(null, 10L, null, null))));
    }

    @Test
    public void testSearchByInstructorNoMatch() {
        assertEquals(List.of(), sessionIds(search(criteria(null, 99L, null, null))));
    }

    @Test
    public void testSearchByHorse() {
        assertEquals(List.of(2L), sessionIds(search(criteria(null, null, 21L, null))));
    }

    @Test
    public void testSearchByHorseNoMatch() {
        assertEquals(List.of(), sessionIds(search(criteria(null, null, 99L, null))));
    }

    @Test
    public void testSearchByClientExcludesCancelledBookings() {
        assertEquals(List.of(1L), sessionIds(search(criteria(null, null, null, 30L))));
    }

    @Test
    public void testSearchByClientNoMatch() {
        assertEquals(List.of(), sessionIds(search(criteria(null, null, null, 99L))));
    }

    @Test
    public void testSearchFiltersOutSessionsWithBusyInstructor() {
        TrainingSessionSearchCriteria criteria = criteria(null, null, null, null);
        criteria.setInstructorAvailable(Boolean.TRUE);

        assertEquals(List.of(2L), sessionIds(search(criteria)));
    }

    @Test
    public void testSearchFiltersOutSessionsWithBusyHorse() {
        TrainingSessionSearchCriteria criteria = criteria(null, null, null, null);
        criteria.setHorseAvailable(Boolean.TRUE);

        assertEquals(List.of(2L), sessionIds(search(criteria)));
    }

    @Test
    public void testSearchCombinesFilters() {
        assertEquals(List.of(1L), sessionIds(search(criteria(DAY, 10L, 20L, 30L))));
    }

    @Test
    public void testSearchCombinedFiltersNoMatch() {
        assertEquals(List.of(), sessionIds(search(criteria(DAY, 10L, 21L, 30L))));
    }

    @Test(expected = NullPointerException.class)
    public void testConstructorRejectsNullSessionRepository() {
        new TrainingSessionSearchService(null, bookings);
    }

    @Test(expected = NullPointerException.class)
    public void testConstructorRejectsNullBookingRepository() {
        new TrainingSessionSearchService(sessions, null);
    }

    @Test
    public void testSearchRejectsNullCriteria() {
        assertThrows(NullPointerException.class, () -> service.search(null));
    }

    @Test
    public void testSearchPropagatesSessionRepositoryFailure() {
        sessions.failReadAll = true;

        assertThrows(RepositoryException.class,
                () -> service.search(criteria(null, null, null, null)));
    }

    @Test
    public void testSearchPropagatesBookingRepositoryFailure() {
        bookings.failReadAll = true;

        assertThrows(RepositoryException.class,
                () -> service.search(criteria(null, null, null, 30L)));
    }

    private List<TrainingSession> search(TrainingSessionSearchCriteria criteria) {
        return service.search(criteria);
    }

    private TrainingSessionSearchCriteria criteria(LocalDate date, Long instructorId, Long horseId, Long clientId) {
        TrainingSessionSearchCriteria criteria = new TrainingSessionSearchCriteria();
        criteria.setDate(date);
        criteria.setInstructorId(instructorId);
        criteria.setHorseId(horseId);
        criteria.setClientId(clientId);
        return criteria;
    }

    private TrainingSession session(long id, LocalDate date, long instructorId, long horseId) {
        TrainingSession session = new TrainingSession();
        session.setId(id);
        session.setStartAt(date.atTime(10, 0));
        session.setEndAt(date.atTime(11, 0));
        Instructor instructor = new Instructor();
        instructor.setId(instructorId);
        session.setInstructor(instructor);
        session.setParticipatingHorses(List.of(horse(horseId)));
        return session;
    }

    private Horse horse(long id) {
        Horse horse = new Horse();
        horse.setId(id);
        return horse;
    }

    private Booking booking(long id, long clientId, long trainingId, BookingStatus status) {
        Booking booking = new Booking();
        booking.setId(id);
        booking.setStatus(status);
        Client client = new Client();
        client.setId(clientId);
        booking.setClient(client);
        TrainingSession training = new TrainingSession();
        training.setId(trainingId);
        booking.setTraining(training);
        return booking;
    }

    private List<Long> sessionIds(List<TrainingSession> result) {
        return result.stream().map(TrainingSession::getId).collect(Collectors.toList());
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
