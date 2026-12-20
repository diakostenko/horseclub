package ru.sfedu.horseclub.model.horses;

import java.time.LocalDate;
import java.util.List;
import ru.sfedu.horseclub.model.LongIdentifiable;

public class Horse implements LongIdentifiable {
    private Long id;
    private String registeredName;
    private LocalDate birthDate;
    private String breed;
    private HorseSex sex;
    private String coatColor;
    private Double heightAtWithersCm;
    private String registrationNumber;
    private HorseTrainingLevel trainingLevel;
    private HorseWorkStatus workStatus;
    private List<HorseFeedingPlan> feedingPlans;
    private Stall currentStall;

    public Horse() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRegisteredName() {
        return registeredName;
    }

    public void setRegisteredName(String registeredName) {
        this.registeredName = registeredName;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public String getBreed() {
        return breed;
    }

    public void setBreed(String breed) {
        this.breed = breed;
    }

    public HorseSex getSex() {
        return sex;
    }

    public void setSex(HorseSex sex) {
        this.sex = sex;
    }

    public String getCoatColor() {
        return coatColor;
    }

    public void setCoatColor(String coatColor) {
        this.coatColor = coatColor;
    }

    public Double getHeightAtWithersCm() {
        return heightAtWithersCm;
    }

    public void setHeightAtWithersCm(Double heightAtWithersCm) {
        this.heightAtWithersCm = heightAtWithersCm;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }

    public HorseTrainingLevel getTrainingLevel() {
        return trainingLevel;
    }

    public void setTrainingLevel(HorseTrainingLevel trainingLevel) {
        this.trainingLevel = trainingLevel;
    }

    public HorseWorkStatus getWorkStatus() {
        return workStatus;
    }

    public void setWorkStatus(HorseWorkStatus workStatus) {
        this.workStatus = workStatus;
    }

    public List<HorseFeedingPlan> getFeedingPlans() {
        return feedingPlans;
    }

    public void setFeedingPlans(List<HorseFeedingPlan> feedingPlans) {
        this.feedingPlans = feedingPlans;
    }

    public Stall getCurrentStall() {
        return currentStall;
    }

    public void setCurrentStall(Stall currentStall) {
        this.currentStall = currentStall;
    }
}
