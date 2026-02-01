package com.ecorota.carbon.model;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class CalculateRequest {

    @NotBlank
    private String origin;
    @NotBlank
    private String destination;
    @NotNull
    private VehicleType vehicleType;
    @Min(1)
    private int passengers = 1;
    private Integer electricIntensity; // gCO2/kWh

    // getters/setters
    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = origin; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public VehicleType getVehicleType() { return vehicleType; }
    public void setVehicleType(VehicleType vehicleType) { this.vehicleType = vehicleType; }
    public int getPassengers() { return passengers; }
    public void setPassengers(int passengers) { this.passengers = passengers; }
    public Integer getElectricIntensity() { return electricIntensity; }
    public void setElectricIntensity(Integer electricIntensity) { this.electricIntensity = electricIntensity; }
}
