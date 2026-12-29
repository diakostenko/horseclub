package ru.sfedu.horseclub.api.lessons;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.lessons.Booking;
import ru.sfedu.horseclub.model.lessons.BookingStatus;
import ru.sfedu.horseclub.model.lessons.TrainingSession;
import ru.sfedu.horseclub.model.lessons.TrainingStatus;
import ru.sfedu.horseclub.model.people.Client;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Сервис вариантов использования «Записаться на тренировку»,
 * «Записаться на групповую тренировку», «Перенести тренировку» и «Отменить запись».
 */
public class TrainingBookingService {
    private static final Logger log = LogManager.getLogger(TrainingBookingService.class);

    private final ICrudRepository<Booking> bookings;
    private final ICrudRepository<TrainingSession> sessions;
    private final ICrudRepository<Client> clients;
    private final TrainingResourceAvailabilityService availability;

    /**
     * Создаёт сервис записи на тренировки.
     *
     * @param bookings репозиторий записей
     * @param sessions репозиторий тренировок
     * @param clients репозиторий клиентов
     * @throws NullPointerException если какой-либо репозиторий равен null
     */
    public TrainingBookingService(ICrudRepository<Booking> bookings,
                                  ICrudRepository<TrainingSession> sessions,
                                  ICrudRepository<Client> clients) {
        this.bookings = Objects.requireNonNull(bookings, "bookings repository must not be null");
        this.sessions = Objects.requireNonNull(sessions, "sessions repository must not be null");
        this.clients = Objects.requireNonNull(clients, "clients repository must not be null");
        this.availability = new TrainingResourceAvailabilityService(sessions);
    }

    /**
     * Записаться на тренировку с проверкой занятости инструктора и лошадей.
     *
     * @param bookingId идентификатор создаваемой записи
     * @param clientId идентификатор клиента
     * @param trainingSessionId идентификатор тренировки
     * @return подтверждённая запись
     * @throws IllegalArgumentException если клиент или тренировка не найдены
     * @throws IllegalStateException если тренировка недоступна, заполнена или клиент уже записан
     * @throws NullPointerException если обязательный параметр равен null
     */
    public Booking book(Long bookingId, Long clientId, Long trainingSessionId) {
        return createBooking(bookingId, clientId, trainingSessionId, false);
    }

    /**
     * Записаться на групповую тренировку.
     *
     * @param bookingId идентификатор создаваемой записи
     * @param clientId идентификатор клиента
     * @param trainingSessionId идентификатор групповой тренировки
     * @return подтверждённая запись
     * @throws IllegalArgumentException если клиент или тренировка не найдены
     * @throws IllegalStateException если тренировка не групповая, недоступна, заполнена или клиент уже записан
     * @throws NullPointerException если обязательный параметр равен null
     */
    public Booking bookGroup(Long bookingId, Long clientId, Long trainingSessionId) {
        return createBooking(bookingId, clientId, trainingSessionId, true);
    }

    /**
     * Общая логика индивидуальной и групповой записи.
     *
     * @param bookingId идентификатор записи
     * @param clientId идентификатор клиента
     * @param trainingSessionId идентификатор тренировки
     * @param groupBooking true для групповой записи
     * @return подтверждённая запись
     * @throws IllegalArgumentException если клиент или тренировка не найдены
     * @throws IllegalStateException если запись невозможна
     * @throws NullPointerException если обязательный параметр равен null
     */
    private Booking createBooking(Long bookingId, Long clientId, Long trainingSessionId, boolean groupBooking) {
        log.debug("book[0]: booking={} client={} training={} group={}",
                bookingId, clientId, trainingSessionId, groupBooking);
        try {
            Objects.requireNonNull(bookingId, "bookingId must not be null");
            Objects.requireNonNull(clientId, "clientId must not be null");
            Objects.requireNonNull(trainingSessionId, "trainingSessionId must not be null");

            Client client = clients.readById(clientId)
                    .orElseThrow(() -> new IllegalArgumentException("Client not found: " + clientId));
            TrainingSession session = scheduledSession(trainingSessionId);
            if (groupBooking && (session.getMaxParticipants() == null || session.getMaxParticipants() < 2)) {
                throw new IllegalStateException("Training session is not configured for group bookings: "
                        + trainingSessionId);
            }
            ensureResourceAvailability(session);
            ensureCapacity(session, null);
            ensureNoActiveDuplicate(clientId, trainingSessionId);

            Booking booking = new Booking();
            booking.setId(bookingId);
            booking.setClient(client);
            booking.setTraining(session);
            booking.setCreatedAt(LocalDateTime.now());
            booking.setStatus(BookingStatus.CONFIRMED);
            bookings.create(booking);
            log.info("book[0]: booking={} client={} training={}", bookingId, clientId, trainingSessionId);
            return booking;
        } catch (RuntimeException e) {
            log.error("book[0]: booking={} client={} training={} failed", bookingId, clientId, trainingSessionId, e);
            throw e;
        }
    }

    /**
     * Перенести тренировку: переносит запись на другую тренировку.
     *
     * @param bookingId идентификатор записи
     * @param trainingSessionId идентификатор новой тренировки
     * @return обновлённая запись; без изменений, если тренировка та же
     * @throws IllegalArgumentException если запись или тренировка не найдены
     * @throws IllegalStateException если перенос невозможен
     * @throws RepositoryException если изменение не сохранено
     * @throws NullPointerException если обязательный параметр равен null
     */
    public Booking reschedule(Long bookingId, Long trainingSessionId) {
        log.debug("reschedule[0]: booking={} training={}", bookingId, trainingSessionId);
        try {
            Objects.requireNonNull(bookingId, "bookingId must not be null");
            Objects.requireNonNull(trainingSessionId, "trainingSessionId must not be null");

            Booking booking = findBooking(bookingId);
            requireActive(booking);
            Long clientId = requireClientId(booking);
            TrainingSession session = scheduledSession(trainingSessionId);
            Long currentSessionId = booking.getTraining() == null ? null : booking.getTraining().getId();
            if (trainingSessionId.equals(currentSessionId)) {
                return booking;
            }

            ensureCapacity(session, bookingId);
            ensureResourceAvailability(session);
            ensureNoActiveDuplicate(clientId, trainingSessionId);
            booking.setTraining(session);
            if (!bookings.update(booking)) {
                throw new RepositoryException("Cannot reschedule booking " + bookingId);
            }
            log.info("reschedule[0]: booking={} training={}", bookingId, trainingSessionId);
            return booking;
        } catch (RuntimeException e) {
            log.error("reschedule[0]: booking={} training={} failed", bookingId, trainingSessionId, e);
            throw e;
        }
    }

    /**
     * Отменить запись на тренировку.
     *
     * @param bookingId идентификатор записи
     * @param reason причина отмены, может быть null
     * @return отменённая запись
     * @throws IllegalArgumentException если запись не найдена
     * @throws IllegalStateException если запись уже неактивна
     * @throws RepositoryException если изменение не сохранено
     * @throws NullPointerException если bookingId равен null
     */
    public Booking cancel(Long bookingId, String reason) {
        log.debug("cancel[0]: booking={}", bookingId);
        try {
            Objects.requireNonNull(bookingId, "bookingId must not be null");

            Booking booking = findBooking(bookingId);
            requireActive(booking);
            booking.setStatus(BookingStatus.CANCELLED);
            booking.setCancelledAt(LocalDateTime.now());
            booking.setCancellationReason(reason);
            if (!bookings.update(booking)) {
                throw new RepositoryException("Cannot cancel booking " + bookingId);
            }
            log.info("cancel[0]: booking={}", bookingId);
            return booking;
        } catch (RuntimeException e) {
            log.error("cancel[0]: booking={} failed", bookingId, e);
            throw e;
        }
    }

    /**
     * Находит запись.
     *
     * @param bookingId идентификатор записи
     * @return найденная запись
     * @throws IllegalArgumentException если запись не найдена
     */
    private Booking findBooking(Long bookingId) {
        return bookings.readById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found: " + bookingId));
    }

    /**
     * Находит запланированную тренировку.
     *
     * @param sessionId идентификатор тренировки
     * @return тренировка в статусе SCHEDULED
     * @throws IllegalArgumentException если тренировка не найдена
     * @throws IllegalStateException если тренировка не запланирована
     */
    private TrainingSession scheduledSession(Long sessionId) {
        TrainingSession session = sessions.readById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Training session not found: " + sessionId));
        if (session.getStatus() != TrainingStatus.SCHEDULED) {
            throw new IllegalStateException("Training session is not scheduled: " + sessionId);
        }
        return session;
    }

    /**
     * Проверяет занятость инструктора и лошадей тренировки.
     *
     * @param session тренировка
     * @throws IllegalStateException если инструктор или лошадь недоступны
     */
    private void ensureResourceAvailability(TrainingSession session) {
        if (session.getInstructor() == null || session.getInstructor().getId() == null) {
            throw new IllegalStateException("Training session has no instructor: " + session.getId());
        }
        LocalDateTime startAt = session.getStartAt();
        LocalDateTime endAt = session.getEndAt();
        if (!availability.isInstructorAvailable(session.getInstructor().getId(),
                startAt, endAt, session.getId())) {
            throw new IllegalStateException("Instructor is not available for training session: " + session.getId());
        }

        if (session.getParticipatingHorses() == null) {
            return;
        }
        session.getParticipatingHorses().forEach(horse -> {
            if (horse == null || horse.getId() == null) {
                throw new IllegalStateException("Training session has a horse without an ID: " + session.getId());
            }
            if (!availability.isHorseAvailable(horse.getId(), startAt, endAt, session.getId())) {
                throw new IllegalStateException("Horse " + horse.getId()
                        + " is not available for training session: " + session.getId());
            }
        });
    }

    /**
     * Проверяет наличие свободных мест.
     *
     * @param session тренировка
     * @param excludedBookingId запись, не учитываемая при подсчёте, или null
     * @throws IllegalStateException если мест нет или вместимость некорректна
     */
    private void ensureCapacity(TrainingSession session, Long excludedBookingId) {
        Integer capacity = session.getMaxParticipants();
        if (capacity == null) {
            return;
        }
        if (capacity <= 0) {
            throw new IllegalStateException("Training session has invalid capacity: " + session.getId());
        }
        long activeBookings = bookings.readAll().stream()
                .filter(booking -> booking.getStatus() != BookingStatus.CANCELLED)
                .filter(booking -> booking.getTraining() != null
                        && session.getId().equals(booking.getTraining().getId()))
                .filter(booking -> excludedBookingId == null || !excludedBookingId.equals(booking.getId()))
                .count();
        if (activeBookings >= capacity) {
            throw new IllegalStateException("Training session is full: " + session.getId());
        }
    }

    /**
     * Проверяет, что у клиента нет активной записи на эту тренировку.
     *
     * @param clientId идентификатор клиента
     * @param sessionId идентификатор тренировки
     * @throws IllegalStateException если такая запись есть
     */
    private void ensureNoActiveDuplicate(Long clientId, Long sessionId) {
        boolean alreadyBooked = bookings.readAll().stream()
                .filter(booking -> booking.getStatus() != BookingStatus.CANCELLED)
                .filter(booking -> booking.getClient() != null
                        && clientId.equals(booking.getClient().getId()))
                .anyMatch(booking -> booking.getTraining() != null
                        && sessionId.equals(booking.getTraining().getId()));
        if (alreadyBooked) {
            throw new IllegalStateException("Client already has an active booking for training " + sessionId);
        }
    }

    /**
     * Проверяет, что запись активна.
     *
     * @param booking запись
     * @throws IllegalStateException если статус не REQUESTED и не CONFIRMED
     */
    private void requireActive(Booking booking) {
        if (booking.getStatus() != BookingStatus.REQUESTED && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new IllegalStateException("Booking is not active: " + booking.getId());
        }
    }

    /**
     * Возвращает идентификатор клиента записи.
     *
     * @param booking запись
     * @return идентификатор клиента
     * @throws IllegalStateException если клиент не задан
     */
    private Long requireClientId(Booking booking) {
        if (booking.getClient() == null || booking.getClient().getId() == null) {
            throw new IllegalStateException("Booking has no client: " + booking.getId());
        }
        return booking.getClient().getId();
    }
}
