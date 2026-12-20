package ru.sfedu.horseclub.model.horses;

import java.time.LocalDate;
import ru.sfedu.horseclub.model.LongIdentifiable;

public class HorseHealthRecord implements LongIdentifiable {
    private Long id;
    private LocalDate recordedOn;
    private HealthEventType eventType;
    private String description;
    private String practitionerName;
    private LocalDate followUpDate;
    private String outcome;
    private Horse horse;

    public HorseHealthRecord() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getRecordedOn() {
        return recordedOn;
    }

    public void setRecordedOn(LocalDate recordedOn) {
        this.recordedOn = recordedOn;
    }

    public HealthEventType getEventType() {
        return eventType;
    }

    public void setEventType(HealthEventType eventType) {
        this.eventType = eventType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getPractitionerName() {
        return practitionerName;
    }

    public void setPractitionerName(String practitionerName) {
        this.practitionerName = practitionerName;
    }

    public LocalDate getFollowUpDate() {
        return followUpDate;
    }

    public void setFollowUpDate(LocalDate followUpDate) {
        this.followUpDate = followUpDate;
    }

    public String getOutcome() {
        return outcome;
    }

    public void setOutcome(String outcome) {
        this.outcome = outcome;
    }

    public Horse getHorse() {
        return horse;
    }

    public void setHorse(Horse horse) {
        this.horse = horse;
    }
}
