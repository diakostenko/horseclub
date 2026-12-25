package ru.sfedu.horseclub.api.lessons;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.lessons.TrainingSession;
import ru.sfedu.horseclub.model.lessons.TrainingStatus;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.function.Predicate;

public class TrainingResourceAvailabilityService {
    private static final Logger log = LogManager.getLogger(TrainingResourceAvailabilityService.class);

    private final ICrudRepository<TrainingSession> sessions;

    public TrainingResourceAvailabilityService(ICrudRepository<TrainingSession> sessions) {
        this.sessions = Objects.requireNonNull(sessions, "sessions repository must not be null");
    }

    public boolean isInstructorAvailable(Long instructorId, LocalDateTime startAt, LocalDateTime endAt) {
        return isInstructorAvailable(instructorId, startAt, endAt, null);
    }

    public boolean isInstructorAvailable(Long instructorId,
                                         LocalDateTime startAt,
                                         LocalDateTime endAt,
                                         Long excludedSessionId) {
        Objects.requireNonNull(instructorId, "instructorId must not be null");
        validateInterval(startAt, endAt);

        return isAvailable(startAt, endAt, session ->
                session.getInstructor() != null
                        && instructorId.equals(session.getInstructor().getId()), excludedSessionId);
    }

    public boolean isHorseAvailable(Long horseId, LocalDateTime startAt, LocalDateTime endAt) {
        return isHorseAvailable(horseId, startAt, endAt, null);
    }

    public boolean isHorseAvailable(Long horseId,
                                    LocalDateTime startAt,
                                    LocalDateTime endAt,
                                    Long excludedSessionId) {
        Objects.requireNonNull(horseId, "horseId must not be null");
        validateInterval(startAt, endAt);

        return isAvailable(startAt, endAt, session ->
                session.getParticipatingHorses() != null
                        && session.getParticipatingHorses().stream()
                        .anyMatch(horse -> horse != null && horseId.equals(horse.getId())),
                excludedSessionId);
    }

    private boolean isAvailable(LocalDateTime requestedStart,
                                LocalDateTime requestedEnd,
                                Predicate<TrainingSession> usesResource,
                                Long excludedSessionId) {
        try {
            boolean available = sessions.readAll().stream()
                    .filter(session -> session != null && session.getStatus() != TrainingStatus.CANCELLED)
                    .filter(session -> excludedSessionId == null
                            || !excludedSessionId.equals(session.getId()))
                    .filter(usesResource)
                    .noneMatch(session -> overlaps(session, requestedStart, requestedEnd));
            log.info("availability[0]: available={}", available);
            return available;
        } catch (RepositoryException e) {
            log.error("availability[1]: {}", e.getMessage());
            throw e;
        } catch (IllegalStateException e) {
            log.error("availability[2]: {}", e.getMessage());
            throw e;
        }
    }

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

    private void validateInterval(LocalDateTime startAt, LocalDateTime endAt) {
        Objects.requireNonNull(startAt, "startAt must not be null");
        Objects.requireNonNull(endAt, "endAt must not be null");
        if (!startAt.isBefore(endAt)) {
            throw new IllegalArgumentException("startAt must be before endAt");
        }
    }
}
