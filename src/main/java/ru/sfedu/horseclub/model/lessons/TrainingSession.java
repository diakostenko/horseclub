package ru.sfedu.horseclub.model.lessons;

import ru.sfedu.horseclub.model.horses.Horse;
import java.time.LocalDateTime;
import java.util.List;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.people.Instructor;

public class TrainingSession implements LongIdentifiable {
    private Long id;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private TrainingStatus status;
    private Integer maxParticipants;
    private String sessionObjective;
    private String instructorNotes;
    private Instructor instructor;
    private Arena arena;
    private TrainingType trainingType;
    private List<Horse> participatingHorses;

    public TrainingSession() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getStartAt() {
        return startAt;
    }

    public void setStartAt(LocalDateTime startAt) {
        this.startAt = startAt;
    }

    public LocalDateTime getEndAt() {
        return endAt;
    }

    public void setEndAt(LocalDateTime endAt) {
        this.endAt = endAt;
    }

    public TrainingStatus getStatus() {
        return status;
    }

    public void setStatus(TrainingStatus status) {
        this.status = status;
    }

    public Integer getMaxParticipants() {
        return maxParticipants;
    }

    public void setMaxParticipants(Integer maxParticipants) {
        this.maxParticipants = maxParticipants;
    }

    public String getSessionObjective() {
        return sessionObjective;
    }

    public void setSessionObjective(String sessionObjective) {
        this.sessionObjective = sessionObjective;
    }

    public String getInstructorNotes() {
        return instructorNotes;
    }

    public void setInstructorNotes(String instructorNotes) {
        this.instructorNotes = instructorNotes;
    }

    public Instructor getInstructor() {
        return instructor;
    }

    public void setInstructor(Instructor instructor) {
        this.instructor = instructor;
    }

    public Arena getArena() {
        return arena;
    }

    public void setArena(Arena arena) {
        this.arena = arena;
    }

    public TrainingType getTrainingType() {
        return trainingType;
    }

    public void setTrainingType(TrainingType trainingType) {
        this.trainingType = trainingType;
    }

    public List<Horse> getParticipatingHorses() {
        return participatingHorses;
    }

    public void setParticipatingHorses(List<Horse> participatingHorses) {
        this.participatingHorses = participatingHorses;
    }
}
