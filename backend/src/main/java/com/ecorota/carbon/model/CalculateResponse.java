package com.ecorota.carbon.model;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class CalculateResponse {
    private double distance_km;
    private double emission_g;
    private double emission_kg;
    private double reference_emission_g;
    private double reference_emission_kg;
    private double saved_g;
    private double saved_kg;
    private double saved_percent;
    private Object geojson;

    // getters/setters
    public double getDistance_km() { return distance_km; }
    public void setDistance_km(double distance_km) { this.distance_km = distance_km; }
    public double getEmission_g() { return emission_g; }
    public void setEmission_g(double emission_g) { this.emission_g = emission_g; }
    public double getEmission_kg() { return emission_kg; }
    public void setEmission_kg(double emission_kg) { this.emission_kg = emission_kg; }
    public double getReference_emission_g() { return reference_emission_g; }
    public void setReference_emission_g(double reference_emission_g) { this.reference_emission_g = reference_emission_g; }
    public double getReference_emission_kg() { return reference_emission_kg; }
    public void setReference_emission_kg(double reference_emission_kg) { this.reference_emission_kg = reference_emission_kg; }
    public double getSaved_g() { return saved_g; }
    public void setSaved_g(double saved_g) { this.saved_g = saved_g; }
    public double getSaved_kg() { return saved_kg; }
    public void setSaved_kg(double saved_kg) { this.saved_kg = saved_kg; }
    public double getSaved_percent() { return saved_percent; }
    public void setSaved_percent(double saved_percent) { this.saved_percent = saved_percent; }
    public Object getGeojson() { return geojson; }
    public void setGeojson(Object geojson) { this.geojson = geojson; }
}
