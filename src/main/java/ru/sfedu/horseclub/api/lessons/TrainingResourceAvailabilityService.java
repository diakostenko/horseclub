package ru.sfedu.horseclub.api.lessons;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.model.lessons.TrainingSession;
import ru.sfedu.horseclub.model.lessons.TrainingStatus;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Сервис вариантов использования «Проверить занятость инструктора»
 * и «Проверить занятость лошади».
 */
public class TrainingResourceAvailabilityService {
    private static final Logger log = LogManager.getLogger(TrainingResourceAvailabilityService.class);

    private final ICrudRepository<TrainingSession> sessions;

    /**
     * Создаёт сервис проверки занятости.
     *
     * @param sessions репозиторий тренировок
     * @throws NullPointerException если репозиторий равен null
     */
    public TrainingResourceAvailabilityService(ICrudRepository<TrainingSession> sessions) {
        this.sessions = Objects.requireNonNull(sessions, "sessions repository must not be null");
    }

    /**
     * Проверить занятость инструктора.
     *
     * @param instructorId идентификатор инструктора
     * @param startAt начало интервала
     * @param endAt окончание интервала, позже startAt
     * @return true, если инструктор свободен
     * @throws IllegalArgumentException если начало не раньше окончания
     * @throws IllegalStateException если у тренировки некорректный интервал
     * @throws NullPointerException если обязательный параметр равен null
     */
    public boolean isInstructorAvailable(Long instructorId, LocalDateTime startAt, LocalDateTime endAt) {
        return isInstructorAvailable(instructorId, startAt, endAt, null);
    }

    /**
     * Проверить занятость инструктора без учёта одной тренировки.
     *
     * @param instructorId идентификатор инструктора
     * @param startAt начало интервала
     * @param endAt окончание интервала, позже startAt
     * @param excludedSessionId тренировка, не учитываемая при проверке, или null
     * @return true, если инструктор свободен
     * @throws IllegalArgumentException если начало не раньше окончания
     * @throws IllegalStateException если у тренировки некорректный интервал
     * @throws NullPointerException если обязательный параметр равен null
     */
    public boolean isInstructorAvailable(Long instructorId,
                                         LocalDateTime startAt,
                                         LocalDateTime endAt,
                                         Long excludedSessionId) {
        log.debug("availability[0]: instructorId={} start={} end={} excluded={}", instructorId, startAt, endAt, excludedSessionId);
        try {
            Objects.requireNonNull(instructorId, "instructorId must not be null");
            validateInterval(startAt, endAt);

            return isAvailable(startAt, endAt, session ->
                    session.getInstructor() != null
                            && instructorId.equals(session.getInstructor().getId()), excludedSessionId);
        } catch (RuntimeException e) {
            log.error("availability[0]: instructorId={} failed", instructorId, e);
            throw e;
        }
    }

    /**
     * Проверить занятость лошади.
     *
     * @param horseId идентификатор лошади
     * @param startAt начало интервала
     * @param endAt окончание интервала, позже startAt
     * @return true, если лошадь свободна
     * @throws IllegalArgumentException если начало не раньше окончания
     * @throws IllegalStateException если у тренировки некорректный интервал
     * @throws NullPointerException если обязательный параметр равен null
     */
    public boolean isHorseAvailable(Long horseId, LocalDateTime startAt, LocalDateTime endAt) {
        return isHorseAvailable(horseId, startAt, endAt, null);
    }

    /**
     * Проверить занятость лошади без учёта одной тренировки.
     *
     * @param horseId идентификатор лошади
     * @param startAt начало интервала
     * @param endAt окончание интервала, позже startAt
     * @param excludedSessionId тренировка, не учитываемая при проверке, или null
     * @return true, если лошадь свободна
     * @throws IllegalArgumentException если начало не раньше окончания
     * @throws IllegalStateException если у тренировки некорректный интервал
     * @throws NullPointerException если обязательный параметр равен null
     */
    public boolean isHorseAvailable(Long horseId,
                                    LocalDateTime startAt,
                                    LocalDateTime endAt,
                                    Long excludedSessionId) {
        log.debug("availability[0]: horseId={} start={} end={} excluded={}", horseId, startAt, endAt, excludedSessionId);
        try {
            Objects.requireNonNull(horseId, "horseId must not be null");
            validateInterval(startAt, endAt);

            return isAvailable(startAt, endAt, session ->
                    session.getParticipatingHorses() != null
                            && session.getParticipatingHorses().stream()
                            .anyMatch(horse -> horse != null && horseId.equals(horse.getId())),
                    excludedSessionId);
        } catch (RuntimeException e) {
            log.error("availability[0]: horseId={} failed", horseId, e);
            throw e;
        }
    }

    /**
     * Проверяет, свободен ли ресурс в интервале.
     *
     * @param requestedStart начало интервала
     * @param requestedEnd окончание интервала
     * @param usesResource отбирает тренировки, использующие ресурс
     * @param excludedSessionId тренировка, не учитываемая при проверке, или null
     * @return true, если пересечений нет
     * @throws IllegalStateException если у тренировки некорректный интервал
     */
    private boolean isAvailable(LocalDateTime requestedStart,
                                LocalDateTime requestedEnd,
                                Predicate<TrainingSession> usesResource,
                                Long excludedSessionId) {
        boolean available = sessions.readAll().stream()
                .filter(session -> session != null && session.getStatus() != TrainingStatus.CANCELLED)
                .filter(session -> excludedSessionId == null
                        || !excludedSessionId.equals(session.getId()))
                .filter(usesResource)
                .noneMatch(session -> overlaps(session, requestedStart, requestedEnd));
        log.info("availability[0]: available={}", available);
        return available;
    }

    /**
     * Определяет, пересекается ли тренировка с интервалом.
     *
     * @param session тренировка
     * @param requestedStart начало интервала
     * @param requestedEnd окончание интервала
     * @return true, если интервалы пересекаются
     * @throws IllegalStateException если интервал тренировки неполон или некорректен
     */
    private boolean overlaps(TrainingSession session,
                             LocalDateTime requestedStart,
                             LocalDateTime requestedEnd) {
        LocalDateTime sessionStart = session.getStartAt();
        LocalDateTime sessionEnd = session.getEndAt();
        if (sessionStart == null || sessionEnd == null) {
            throw new IllegalStateException("Training session id=" + session.getId()
                    + " has an incomplete time interval");
        }
        if (!sessionStart.isBefore(sessionEnd)) {
            throw new IllegalStateException("Training session id=" + session.getId()
                    + " has an invalid time interval");
        }
        return sessionStart.isBefore(requestedEnd) && sessionEnd.isAfter(requestedStart);
    }

    /**
     * Проверяет интервал времени.
     *
     * @param startAt начало
     * @param endAt окончание
     * @throws IllegalArgumentException если начало не раньше окончания
     * @throws NullPointerException если обязательный параметр равен null
     */
    private void validateInterval(LocalDateTime startAt, LocalDateTime endAt) {
        Objects.requireNonNull(startAt, "startAt must not be null");
        Objects.requireNonNull(endAt, "endAt must not be null");
        if (!startAt.isBefore(endAt)) {
            throw new IllegalArgumentException("startAt must be before endAt");
        }
    }
}
