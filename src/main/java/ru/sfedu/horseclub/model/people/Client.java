package ru.sfedu.horseclub.model.people;

import java.time.LocalDate;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.common.RidingLevel;
import ru.sfedu.horseclub.model.common.TrainingDiscipline;

public class Client implements LongIdentifiable {
    private Long id;
    private LocalDate memberSince;
    private ClientStatus status;
    private RidingLevel experienceLevel;
    private TrainingDiscipline preferredDiscipline;
    private String ridingGoals;
    private Person person;

    public Client() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getMemberSince() {
        return memberSince;
    }

    public void setMemberSince(LocalDate memberSince) {
        this.memberSince = memberSince;
    }

    public ClientStatus getStatus() {
        return status;
    }

    public void setStatus(ClientStatus status) {
        this.status = status;
    }

    public RidingLevel getExperienceLevel() {
        return experienceLevel;
    }

    public void setExperienceLevel(RidingLevel experienceLevel) {
        this.experienceLevel = experienceLevel;
    }

    public TrainingDiscipline getPreferredDiscipline() {
        return preferredDiscipline;
    }

    public void setPreferredDiscipline(TrainingDiscipline preferredDiscipline) {
        this.preferredDiscipline = preferredDiscipline;
    }

    public String getRidingGoals() {
        return ridingGoals;
    }

    public void setRidingGoals(String ridingGoals) {
        this.ridingGoals = ridingGoals;
    }

    public Person getPerson() {
        return person;
    }

    public void setPerson(Person person) {
        this.person = person;
    }
}
