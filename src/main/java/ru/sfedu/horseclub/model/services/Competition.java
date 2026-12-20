package ru.sfedu.horseclub.model.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.common.TrainingDiscipline;

public class Competition implements LongIdentifiable {
    private Long id;
    private String name;
    private TrainingDiscipline discipline;
    private String venue;
    private LocalDateTime startAt;
    private LocalDate registrationDeadline;
    private CompetitionStatus status;

    public Competition() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public TrainingDiscipline getDiscipline() {
        return discipline;
    }

    public void setDiscipline(TrainingDiscipline discipline) {
        this.discipline = discipline;
    }

    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = venue;
    }

    public LocalDateTime getStartAt() {
        return startAt;
    }

    public void setStartAt(LocalDateTime startAt) {
        this.startAt = startAt;
    }

    public LocalDate getRegistrationDeadline() {
        return registrationDeadline;
    }

    public void setRegistrationDeadline(LocalDate registrationDeadline) {
        this.registrationDeadline = registrationDeadline;
    }

    public CompetitionStatus getStatus() {
        return status;
    }

    public void setStatus(CompetitionStatus status) {
        this.status = status;
    }
}
