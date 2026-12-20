package ru.sfedu.horseclub.model.horses;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import ru.sfedu.horseclub.model.LongIdentifiable;

public class HorseFeedingPlan implements LongIdentifiable {
    private Long id;
    private LocalDate validFrom;
    private LocalDate validUntil;
    private List<LocalTime> feedingTimes;
    private Map<String, Double> ingredientAmountsGrams;
    private String notes;

    public HorseFeedingPlan() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getValidFrom() {
        return validFrom;
    }

    public void setValidFrom(LocalDate validFrom) {
        this.validFrom = validFrom;
    }

    public LocalDate getValidUntil() {
        return validUntil;
    }

    public void setValidUntil(LocalDate validUntil) {
        this.validUntil = validUntil;
    }

    public List<LocalTime> getFeedingTimes() {
        return feedingTimes;
    }

    public void setFeedingTimes(List<LocalTime> feedingTimes) {
        this.feedingTimes = feedingTimes;
    }

    public Map<String, Double> getIngredientAmountsGrams() {
        return ingredientAmountsGrams;
    }

    public void setIngredientAmountsGrams(Map<String, Double> ingredientAmountsGrams) {
        this.ingredientAmountsGrams = ingredientAmountsGrams;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
