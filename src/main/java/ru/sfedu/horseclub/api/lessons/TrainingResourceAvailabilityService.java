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

    /**
     * Creates an availability service for the selected provider's training-session repository.
     *
     * @param sessions repository containing training sessions
     */
    public TrainingResourceAvailabilityService(ICrudRepository<TrainingSession> sessions) {
        this.sessions = Objects.requireNonNull(sessions, "sessions repository must not be null");
    }

    /**
     * Checks whether an instructor has no non-cancelled session overlapping the requested interval.
     *
     * @param instructorId instructor identifier
     * @param startAt inclusive start of the requested interval
     * @param endAt exclusive end of the requested interval
     * @return true when the instructor is available
     */
    public boolean isInstructorAvailable(Long instructorId, LocalDateTime startAt, LocalDateTime endAt) {
        Objects.requireNonNull(instructorId, "instructorId must not be null");
        validateInterval(startAt, endAt);

        return isAvailable(startAt, endAt, session ->
                session.getInstructor() != null
                        && instructorId.equals(session.getInstructor().getId()));
    }

    /**
     * Checks whether a horse has no non-cancelled session overlapping the requested interval.
     *
     * @param horseId horse identifier
     * @param startAt inclusive start of the requested interval
     * @param endAt exclusive end of the requested interval
     * @return true when the horse is available
     */
    public boolean isHorseAvailable(Long horseId, LocalDateTime startAt, LocalDateTime endAt) {
        Objects.requireNonNull(horseId, "horseId must not be null");
        validateInterval(startAt, endAt);

        return isAvailable(startAt, endAt, session ->
                session.getParticipatingHorses() != null
                        && session.getParticipatingHorses().stream()
                        .anyMatch(horse -> horse != null && horseId.equals(horse.getId())));
    }

    private boolean isAvailable(LocalDateTime requestedStart,
                                LocalDateTime requestedEnd,
                                Predicate<TrainingSession> usesResource) {
        try {
            boolean available = sessions.readAll().stream()
                    .filter(session -> session != null && session.getStatus() != TrainingStatus.CANCELLED)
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
