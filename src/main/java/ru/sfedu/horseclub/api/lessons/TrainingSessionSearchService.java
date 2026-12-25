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

public class TrainingSessionSearchService {
    private static final Logger log = LogManager.getLogger(TrainingSessionSearchService.class);

    private final ICrudRepository<TrainingSession> sessions;
    private final ICrudRepository<Booking> bookings;
    private final TrainingResourceAvailabilityService availability;

    public TrainingSessionSearchService(ICrudRepository<TrainingSession> sessions,
                                        ICrudRepository<Booking> bookings) {
        this.sessions = Objects.requireNonNull(sessions, "sessions repository must not be null");
        this.bookings = Objects.requireNonNull(bookings, "bookings repository must not be null");
        this.availability = new TrainingResourceAvailabilityService(sessions);
    }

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
        if (criteria.getClientId() != null && !clientTrainingIds.contains(session.getId())) {
            return false;
        }
        return matchesAvailability(session, criteria);
    }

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
