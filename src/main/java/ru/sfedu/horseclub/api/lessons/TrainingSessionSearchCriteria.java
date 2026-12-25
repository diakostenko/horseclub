package ru.sfedu.horseclub.api.lessons;

import java.time.LocalDate;

public class TrainingSessionSearchCriteria {
    private LocalDate date;
    private Long instructorId;
    private Long horseId;
    private Long clientId;
    private Boolean instructorAvailable;
    private Boolean horseAvailable;

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public Long getInstructorId() {
        return instructorId;
    }

    public void setInstructorId(Long instructorId) {
        this.instructorId = instructorId;
    }

    public Long getHorseId() {
        return horseId;
    }

    public void setHorseId(Long horseId) {
        this.horseId = horseId;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    public Boolean getInstructorAvailable() {
        return instructorAvailable;
    }

    public void setInstructorAvailable(Boolean instructorAvailable) {
        this.instructorAvailable = instructorAvailable;
    }

    public Boolean getHorseAvailable() {
        return horseAvailable;
    }

    public void setHorseAvailable(Boolean horseAvailable) {
        this.horseAvailable = horseAvailable;
    }
}
