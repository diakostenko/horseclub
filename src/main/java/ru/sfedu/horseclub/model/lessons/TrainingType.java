package ru.sfedu.horseclub.model.lessons;

import java.util.List;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.common.RidingLevel;
import ru.sfedu.horseclub.model.common.TrainingDiscipline;

public class TrainingType implements LongIdentifiable {
    private Long id;
    private String name;
    private TrainingDiscipline discipline;
    private RidingLevel level;
    private String description;
    private Integer defaultMaxParticipants;
    private String requiredInstructorQualification;
    private List<String> recommendedEquipment;

    public TrainingType() {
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

    public RidingLevel getLevel() {
        return level;
    }

    public void setLevel(RidingLevel level) {
        this.level = level;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getDefaultMaxParticipants() {
        return defaultMaxParticipants;
    }

    public void setDefaultMaxParticipants(Integer defaultMaxParticipants) {
        this.defaultMaxParticipants = defaultMaxParticipants;
    }

    public String getRequiredInstructorQualification() {
        return requiredInstructorQualification;
    }

    public void setRequiredInstructorQualification(String requiredInstructorQualification) {
        this.requiredInstructorQualification = requiredInstructorQualification;
    }

    public List<String> getRecommendedEquipment() {
        return recommendedEquipment;
    }

    public void setRecommendedEquipment(List<String> recommendedEquipment) {
        this.recommendedEquipment = recommendedEquipment;
    }
}
