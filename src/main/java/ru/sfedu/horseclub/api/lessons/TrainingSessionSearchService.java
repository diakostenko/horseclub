package ru.sfedu.horseclub.api.lessons;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.lessons.Booking;
import ru.sfedu.horseclub.model.lessons.BookingStatus;
import ru.sfedu.horseclub.model.lessons.TrainingSession;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Сервис варианта использования «Просматривать тренировки» и его фильтров.
 */
public class TrainingSessionSearchService {
    private static final Logger log = LogManager.getLogger(TrainingSessionSearchService.class);

    private final ICrudRepository<TrainingSession> sessions;
    private final ICrudRepository<Booking> bookings;
    private final TrainingResourceAvailabilityService availability;

    /**
     * Создаёт сервис поиска тренировок.
     *
     * @param sessions репозиторий тренировок
     * @param bookings репозиторий записей
     * @throws NullPointerException если репозиторий равен null
     */
    public TrainingSessionSearchService(ICrudRepository<TrainingSession> sessions,
                                        ICrudRepository<Booking> bookings) {
        this.sessions = Objects.requireNonNull(sessions, "sessions repository must not be null");
        this.bookings = Objects.requireNonNull(bookings, "bookings repository must not be null");
        this.availability = new TrainingResourceAvailabilityService(sessions);
    }

    /**
     * Просмотреть тренировки с фильтрами по дате, инструктору, лошади,
     * клиенту, занятости инструктора и лошади. Заданные фильтры объединяются по «И».
     *
     * @param criteria параметры фильтрации; поле null не фильтрует
     * @return список подходящих тренировок, возможно пустой
     * @throws NullPointerException если criteria равен null
     * @throws RepositoryException если данные не удалось прочитать
     */
    public List<TrainingSession> search(TrainingSessionSearchCriteria criteria) {
        log.debug("search[0]: date={} instructor={} horse={} client={} instructorAvailable={} horseAvailable={}",
                criteria == null ? null : criteria.getDate(),
                criteria == null ? null : criteria.getInstructorId(),
                criteria == null ? null : criteria.getHorseId(),
                criteria == null ? null : criteria.getClientId(),
                criteria == null ? null : criteria.getInstructorAvailable(),
                criteria == null ? null : criteria.getHorseAvailable());
        try {
            Objects.requireNonNull(criteria, "criteria must not be null");

            Set<Long> clientTrainingIds = criteria.getClientId() == null
                    ? Collections.emptySet()
                    : bookings.readAll().stream()
                    .filter(booking -> booking.getStatus() != BookingStatus.CANCELLED)
                    .filter(booking -> booking.getClient() != null
                            && criteria.getClientId().equals(booking.getClient().getId()))
                    .filter(booking -> booking.getTraining() != null
                            && booking.getTraining().getId() != null)
                    .map(booking -> booking.getTraining().getId())
                    .collect(Collectors.toSet());

            List<TrainingSession> result = sessions.readAll().stream()
                    .filter(session -> matches(session, criteria, clientTrainingIds))
                    .collect(Collectors.toList());
            log.info("search[0]: matched training sessions={}", result.size());
            return result;
        } catch (RuntimeException e) {
            log.error("search[0]: failed", e);
            throw e;
        }
    }

    /**
     * Проверяет тренировку по всем фильтрам.
     *
     * @param session тренировка
     * @param criteria параметры фильтрации
     * @param clientTrainingIds тренировки выбранного клиента
     * @return true, если тренировка подходит
     */
    private boolean matches(TrainingSession session,
                            TrainingSessionSearchCriteria criteria,
                            Set<Long> clientTrainingIds) {
        if (session == null) {
            return false;
        }
        if (criteria.getDate() != null
                && (session.getStartAt() == null || !criteria.getDate().equals(session.getStartAt().toLocalDate()))) {
            return false;
        }
        if (criteria.getInstructorId() != null
                && (session.getInstructor() == null
                || !criteria.getInstructorId().equals(session.getInstructor().getId()))) {
            return false;
        }
        if (criteria.getHorseId() != null
                && (session.getParticipatingHorses() == null
                || session.getParticipatingHorses().stream()
                .noneMatch(horse -> horse != null && criteria.getHorseId().equals(horse.getId())))) {
            return false;
        }
        if (criteria.getClientId() != null && !clientTrainingIds.contains(session.getId())) {
            return false;
        }
        return matchesAvailability(session, criteria);
    }

    /**
     * Проверяет фильтры занятости.
     *
     * @param session тренировка
     * @param criteria параметры фильтрации
     * @return true, если тренировка подходит
     */
    private boolean matchesAvailability(TrainingSession session, TrainingSessionSearchCriteria criteria) {
        Boolean expectedInstructorAvailability = criteria.getInstructorAvailable();
        if (expectedInstructorAvailability != null) {
            Long instructorId = session.getInstructor() == null ? null : session.getInstructor().getId();
            boolean available = instructorId != null
                    && availability.isInstructorAvailable(instructorId, session.getStartAt(),
                    session.getEndAt(), session.getId());
            if (available != expectedInstructorAvailability) {
                return false;
            }
        }

        Boolean expectedHorseAvailability = criteria.getHorseAvailable();
        if (expectedHorseAvailability != null) {
            List<Horse> horses = session.getParticipatingHorses();
            boolean available = horses != null && !horses.isEmpty()
                    && horses.stream().allMatch(horse -> horse != null && horse.getId() != null
                    && availability.isHorseAvailable(horse.getId(), session.getStartAt(),
                    session.getEndAt(), session.getId()));
            if (available != expectedHorseAvailability) {
                return false;
            }
        }
        return true;
    }
}
