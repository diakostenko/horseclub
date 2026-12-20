package ru.sfedu.horseclub.model.lessons;

import ru.sfedu.horseclub.model.LongIdentifiable;

public class Arena implements LongIdentifiable {
    private Long id;
    private String name;
    private ArenaType arenaType;
    private String surface;
    private Double lengthMeters;
    private Double widthMeters;
    private Boolean covered;
    private ArenaStatus status;
    private Boolean lightingAvailable;

    public Arena() {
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

    public ArenaType getArenaType() {
        return arenaType;
    }

    public void setArenaType(ArenaType arenaType) {
        this.arenaType = arenaType;
    }

    public String getSurface() {
        return surface;
    }

    public void setSurface(String surface) {
        this.surface = surface;
    }

    public Double getLengthMeters() {
        return lengthMeters;
    }

    public void setLengthMeters(Double lengthMeters) {
        this.lengthMeters = lengthMeters;
    }

    public Double getWidthMeters() {
        return widthMeters;
    }

    public void setWidthMeters(Double widthMeters) {
        this.widthMeters = widthMeters;
    }

    public Boolean isCovered() {
        return covered;
    }

    public void setCovered(Boolean covered) {
        this.covered = covered;
    }

    public ArenaStatus getStatus() {
        return status;
    }

    public void setStatus(ArenaStatus status) {
        this.status = status;
    }

    public Boolean isLightingAvailable() {
        return lightingAvailable;
    }

    public void setLightingAvailable(Boolean lightingAvailable) {
        this.lightingAvailable = lightingAvailable;
    }
}
