package ru.sfedu.horseclub.api.lessons;

import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.lessons.Booking;
import ru.sfedu.horseclub.model.lessons.BookingStatus;
import ru.sfedu.horseclub.model.lessons.TrainingSession;
import ru.sfedu.horseclub.model.lessons.TrainingStatus;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.people.Instructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;

public class TrainingBookingServiceTest {
    private final TestRepository<Booking> bookings = new TestRepository<>();
    private final TestRepository<TrainingSession> sessions = new TestRepository<>();
    private final TestRepository<Client> clients = new TestRepository<>();
    private TrainingBookingService service;

    @Before
    public void setUp() {
        service = new TrainingBookingService(bookings, sessions, clients);
        clients.create(client(1L));
        sessions.create(session(10L, 2));
        sessions.create(session(11L, 1));
    }

    @Test
    public void bookCreatesConfirmedBookingForExistingClientAndScheduledSession() {
        Booking booking = service.book(100L, 1L, 10L);

        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertEquals(Long.valueOf(1L), booking.getClient().getId());
        assertEquals(Long.valueOf(10L), booking.getTraining().getId());
        assertNotNull(booking.getCreatedAt());
        assertEquals(booking, bookings.readById(100L).orElseThrow());
    }

    @Test
    public void bookGroupRequiresGroupCapacityAndCreatesBooking() {
        Booking groupBooking = service.bookGroup(100L, 1L, 10L);

        assertEquals(BookingStatus.CONFIRMED, groupBooking.getStatus());
        assertThrows(IllegalStateException.class, () -> service.bookGroup(101L, 1L, 11L));
    }

    @Test
    public void bookRejectsSessionWhenInstructorIsBusy() {
        TrainingSession conflicting = session(12L, 2);
        conflicting.setStartAt(sessions.readById(10L).orElseThrow().getStartAt().plusMinutes(30));
        conflicting.setEndAt(sessions.readById(10L).orElseThrow().getEndAt().plusMinutes(30));
        conflicting.setInstructor(sessions.readById(10L).orElseThrow().getInstructor());
        sessions.create(conflicting);

        assertThrows(IllegalStateException.class, () -> service.book(100L, 1L, 10L));
    }

    @Test
    public void bookRejectsSessionWhenHorseIsBusy() {
        TrainingSession target = sessions.readById(10L).orElseThrow();
        Horse horse = horse(20L);
        target.setParticipatingHorses(List.of(horse));
        sessions.update(target);

        TrainingSession conflicting = session(12L, 2);
        conflicting.setStartAt(target.getStartAt().plusMinutes(30));
        conflicting.setEndAt(target.getEndAt().plusMinutes(30));
        conflicting.setParticipatingHorses(List.of(horse));
        sessions.create(conflicting);

        assertThrows(IllegalStateException.class, () -> service.book(100L, 1L, 10L));
    }

    @Test
    public void bookRejectsUnknownClientOrSession() {
        assertThrows(IllegalArgumentException.class, () -> service.book(101L, 99L, 10L));
        assertThrows(IllegalArgumentException.class, () -> service.book(102L, 1L, 99L));
    }

    @Test
    public void bookRejectsFullSession() {
        bookings.create(booking(90L, 1L, 11L, BookingStatus.CONFIRMED));

        assertThrows(IllegalStateException.class, () -> service.book(101L, 1L, 11L));
    }

    @Test
    public void bookRejectsDuplicateActiveBookingButAllowsRebookingAfterCancellation() {
        bookings.create(booking(90L, 1L, 10L, BookingStatus.CONFIRMED));

        assertThrows(IllegalStateException.class, () -> service.book(91L, 1L, 10L));

        Booking existing = bookings.readById(90L).orElseThrow();
        existing.setStatus(BookingStatus.CANCELLED);
        bookings.update(existing);
        assertEquals(BookingStatus.CONFIRMED, service.book(93L, 1L, 10L).getStatus());
    }

    @Test
    public void rescheduleMovesActiveBookingToAvailableSession() {
        bookings.create(booking(90L, 1L, 10L, BookingStatus.CONFIRMED));

        Booking result = service.reschedule(90L, 11L);

        assertEquals(Long.valueOf(11L), result.getTraining().getId());
        assertEquals(Long.valueOf(11L), bookings.readById(90L).orElseThrow().getTraining().getId());
    }

    @Test
    public void rescheduleRejectsFullTargetAndUnknownBooking() {
        bookings.create(booking(90L, 1L, 10L, BookingStatus.CONFIRMED));
        bookings.create(booking(91L, 2L, 11L, BookingStatus.CONFIRMED));

        assertThrows(IllegalStateException.class, () -> service.reschedule(90L, 11L));
        assertThrows(IllegalArgumentException.class, () -> service.reschedule(999L, 10L));
    }

    @Test
    public void cancelMarksBookingAndPreservesReason() {
        bookings.create(booking(90L, 1L, 10L, BookingStatus.CONFIRMED));

        Booking result = service.cancel(90L, "Client request");

        assertEquals(BookingStatus.CANCELLED, result.getStatus());
        assertEquals("Client request", result.getCancellationReason());
        assertNotNull(result.getCancelledAt());
        assertEquals(BookingStatus.CANCELLED, bookings.readById(90L).orElseThrow().getStatus());
    }

    @Test
    public void completedBookingCannotBeRescheduledOrCancelled() {
        bookings.create(booking(90L, 1L, 10L, BookingStatus.ATTENDED));

        assertThrows(IllegalStateException.class, () -> service.reschedule(90L, 11L));
        assertThrows(IllegalStateException.class, () -> service.cancel(90L, "Too late"));
    }

    @Test
    public void updateFailureIsReported() {
        bookings.create(booking(90L, 1L, 10L, BookingStatus.CONFIRMED));
        bookings.failUpdate = true;

        assertThrows(RepositoryException.class, () -> service.reschedule(90L, 11L));
    }

    private Client client(long id) {
        Client client = new Client();
        client.setId(id);
        return client;
    }

    private TrainingSession session(long id, int capacity) {
        TrainingSession session = new TrainingSession();
        session.setId(id);
        session.setStartAt(LocalDateTime.of(2026, 6, 15, 10, 0).plusDays(id));
        session.setEndAt(session.getStartAt().plusHours(1));
        session.setStatus(TrainingStatus.SCHEDULED);
        session.setMaxParticipants(capacity);
        Instructor instructor = new Instructor();
        instructor.setId(100L + id);
        session.setInstructor(instructor);
        return session;
    }

    private Booking booking(long id, long clientId, long sessionId, BookingStatus status) {
        Booking booking = new Booking();
        booking.setId(id);
        booking.setClient(client(clientId));
        booking.setTraining(session(sessionId, 2));
        booking.setStatus(status);
        return booking;
    }

    private Horse horse(long id) {
        Horse horse = new Horse();
        horse.setId(id);
        return horse;
    }

    private static class TestRepository<T extends LongIdentifiable> implements ICrudRepository<T> {
        private final List<T> entities = new ArrayList<>();
        private boolean failUpdate;

        @Override
        public void create(T entity) {
            if (readById(entity.getId()).isPresent()) {
                throw new RepositoryException("duplicate id");
            }
            entities.add(entity);
        }

        @Override
        public Optional<T> readById(Long id) {
            return entities.stream().filter(entity -> entity.getId().equals(id)).findFirst();
        }

        @Override
        public List<T> readAll() {
            return new ArrayList<>(entities);
        }

        @Override
        public boolean update(T entity) {
            if (failUpdate) {
                throw new RepositoryException("update failed");
            }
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
