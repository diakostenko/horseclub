package ru.sfedu.horseclub.api.lessons;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.lessons.Booking;
import ru.sfedu.horseclub.model.lessons.BookingStatus;
import ru.sfedu.horseclub.model.lessons.TrainingSession;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public class TrainingSessionSearchService {
    private static final Logger log = LogManager.getLogger(TrainingSessionSearchService.class);

    private final ICrudRepository<TrainingSession> sessions;
    private final ICrudRepository<Booking> bookings;

    /**
     * Creates a search service for the repositories of the selected data provider.
     *
     * @param sessions repository containing training sessions
     * @param bookings repository containing client bookings
     */
    public TrainingSessionSearchService(ICrudRepository<TrainingSession> sessions,
                                        ICrudRepository<Booking> bookings) {
        this.sessions = Objects.requireNonNull(sessions, "sessions repository must not be null");
        this.bookings = Objects.requireNonNull(bookings, "bookings repository must not be null");
    }

    /**
     * Searches training sessions by the supplied optional filters. Filters are combined with AND.
     *
     * @param criteria optional date and related entity IDs
     * @return sessions matching every supplied filter
     */
    public List<TrainingSession> search(TrainingSessionSearchCriteria criteria) {
        Objects.requireNonNull(criteria, "criteria must not be null");

        try {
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
        } catch (RepositoryException e) {
            log.error("search[1]: {}", e.getMessage());
            throw e;
        }
    }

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
        return criteria.getClientId() == null || clientTrainingIds.contains(session.getId());
    }
}
