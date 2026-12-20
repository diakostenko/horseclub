package ru.sfedu.horseclub.model.horses;

import ru.sfedu.horseclub.model.LongIdentifiable;

public class Stall implements LongIdentifiable {
    private Long id;
    private String stallNumber;
    private String stableLocation;
    private Double areaSquareMeters;
    private VentilationType ventilationType;
    private FlooringType flooringType;
    private Boolean hasWaterTrough;

    public Stall() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getStallNumber() {
        return stallNumber;
    }

    public void setStallNumber(String stallNumber) {
        this.stallNumber = stallNumber;
    }

    public String getStableLocation() {
        return stableLocation;
    }

    public void setStableLocation(String stableLocation) {
        this.stableLocation = stableLocation;
    }

    public Double getAreaSquareMeters() {
        return areaSquareMeters;
    }

    public void setAreaSquareMeters(Double areaSquareMeters) {
        this.areaSquareMeters = areaSquareMeters;
    }

    public VentilationType getVentilationType() {
        return ventilationType;
    }

    public void setVentilationType(VentilationType ventilationType) {
        this.ventilationType = ventilationType;
    }

    public FlooringType getFlooringType() {
        return flooringType;
    }

    public void setFlooringType(FlooringType flooringType) {
        this.flooringType = flooringType;
    }

    public Boolean isHasWaterTrough() {
        return hasWaterTrough;
    }

    public void setHasWaterTrough(Boolean hasWaterTrough) {
        this.hasWaterTrough = hasWaterTrough;
    }
}
