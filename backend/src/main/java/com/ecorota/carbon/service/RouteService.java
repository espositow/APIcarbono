package com.ecorota.carbon.service;

import com.ecorota.carbon.model.CalculateRequest;
import com.ecorota.carbon.model.CalculateResponse;
import com.ecorota.carbon.model.VehicleType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Service
public class RouteService {

    // fatores padrão gCO2/km
    private static final double FACTOR_CAR_COMBUSTION = 192.0;
    private static final double FACTOR_BICYCLE = 0.0;
    private static final double FACTOR_BUS_PER_PASSENGER = 30.0;
    // consumo elétrico médio (kWh/100km) para cálculo elétrico quando não informado
    private static final double DEFAULT_KWH_PER_100KM = 15.0;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${ors.api.key:}")
    private String orsApiKey; // pode vir vazio; se presente usamos OpenRouteService

    public CalculateResponse calculate(CalculateRequest request){
        // 1) obter coordenadas para origem/destino
        double[] origin = resolveToLatLon(request.getOrigin());
        double[] destination = resolveToLatLon(request.getDestination());

        // 2) obter rota (distance em metros) e geojson (se disponível)
        Map<String, Object> routeInfo = getRoute(origin, destination, request.getVehicleType());
        double distanceMeters = (double) routeInfo.getOrDefault("distance", 0.0);
        Object geojson = routeInfo.get("geojson");

        double distanceKm = distanceMeters / 1000.0;

        // 3) calcular fator de emissão
        double factor = switch (request.getVehicleType()){
            case BICYCLE -> FACTOR_BICYCLE;
            case CAR_COMBUSTION -> FACTOR_CAR_COMBUSTION;
            case CAR_ELECTRIC -> {
                double intensity = request.getElectricIntensity() != null ? request.getElectricIntensity() : 400.0;
                double factorCalc = (DEFAULT_KWH_PER_100KM/100.0) * intensity; // gCO2/km
                yield factorCalc;
            }
            case BUS -> FACTOR_BUS_PER_PASSENGER;
        };

        double emission_g = distanceKm * factor / Math.max(1, request.getPassengers());
        double reference_g = distanceKm * FACTOR_CAR_COMBUSTION / Math.max(1, request.getPassengers());
        double saved_g = reference_g - emission_g;

        CalculateResponse resp = new CalculateResponse();
        resp.setDistance_km(distanceKm);
        resp.setEmission_g(emission_g);
        resp.setEmission_kg(emission_g/1000.0);
        resp.setReference_emission_g(reference_g);
        resp.setReference_emission_kg(reference_g/1000.0);
        resp.setSaved_g(saved_g);
        resp.setSaved_kg(saved_g/1000.0);
        resp.setSaved_percent(reference_g==0?0:(saved_g / reference_g)*100.0);
        if(geojson!=null) resp.setGeojson(geojson);
        return resp;
    }

    private double[] resolveToLatLon(String input){
        // aceita "lat,lon" ou "lon,lat" formatos comuns — tentamos detectar
        if(input==null) return new double[]{0.0,0.0};
        String cleaned = input.trim();
        try{
            if(cleaned.matches("^-?\\d+(?:\\.\\d+)?\\s*,\\s*-?\\d+(?:\\.\\d+)?$")){
                String[] parts = cleaned.split("\\s*,\\s*");
                double a = Double.parseDouble(parts[0]);
                double b = Double.parseDouble(parts[1]);
                // heurística: lat range [-90,90], lon range [-180,180]
                if(Math.abs(a)<=90 && Math.abs(b)<=180){
                    return new double[]{a,b}; // lat,lon
                }else if(Math.abs(b)<=90 && Math.abs(a)<=180){
                    return new double[]{b,a}; // swapped
                }
            }
        }catch(Exception ignored){ }

        // senão usar Nominatim para geocoding
        try{
            return geocodeNominatim(cleaned);
        }catch(Exception e){
            return new double[]{0.0,0.0};
        }
    }

    private double[] geocodeNominatim(String q) throws IOException, InterruptedException {
        String url = "https://nominatim.openstreetmap.org/search?q=" + URLEncoder.encode(q, StandardCharsets.UTF_8) + "&format=json&limit=1&addressdetails=0";
        HttpRequest req = HttpRequest.newBuilder().uri(URI.create(url)).header("User-Agent","EcoRota/1.0 (+https://example.com)").GET().build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if(resp.statusCode()>=200 && resp.statusCode()<300){
            JsonNode arr = mapper.readTree(resp.body());
            if(arr.isArray() && arr.size()>0){
                JsonNode item = arr.get(0);
                double lat = item.get("lat").asDouble();
                double lon = item.get("lon").asDouble();
                return new double[]{lat,lon};
            }
        }
        throw new IOException("Geocoding failed");
    }

    private Map<String,Object> getRoute(double[] origin, double[] destination, VehicleType vehicleType){
        Map<String,Object> result = new HashMap<>();
        try{
            // Prefer OpenRouteService if key is provided
            if(orsApiKey!=null && !orsApiKey.isBlank()){
                String orsProfile = vehicleType==VehicleType.BICYCLE?"cycling-regular":"driving-car";
                String url = String.format("https://api.openrouteservice.org/v2/directions/%s?start=%f,%f&end=%f,%f",
                        orsProfile, origin[1], origin[0], destination[1], destination[0]); // ORS expects lon,lat
                HttpRequest req = HttpRequest.newBuilder().uri(URI.create(url))
                        .header("Authorization", orsApiKey)
                        .header("Accept","application/json")
                        .GET().build();
                HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
                if(resp.statusCode()>=200 && resp.statusCode()<300){
                    JsonNode root = mapper.readTree(resp.body());
                    // ORS returns features[0].properties.summary.distance (meters)
                    JsonNode features = root.path("features");
                    if(features.isArray() && features.size()>0){
                        JsonNode feat = features.get(0);
                        double distance = feat.path("properties").path("summary").path("distance").asDouble(0.0);
                        JsonNode geometry = feat.path("geometry");
                        result.put("distance", distance);
                        result.put("geojson", geometry);
                        return result;
                    }
                }
            }

            // Fallback: OSRM public server (no API key)
            String osrmProfile = vehicleType==VehicleType.BICYCLE?"bike":"driving"; // OSRM typical profiles are driving, bike, foot; some public instances support bike
            // use driving for most if bike unavailable
            if(osrmProfile.equals("bike")) osrmProfile = "driving"; // guard
            String osrmUrl = String.format("https://router.project-osrm.org/route/v1/%s/%f,%f;%f,%f?overview=full&geometries=geojson",
                    osrmProfile, origin[1], origin[0], destination[1], destination[0]);
            HttpRequest req2 = HttpRequest.newBuilder().uri(URI.create(osrmUrl)).header("Accept","application/json").GET().build();
            HttpResponse<String> resp2 = http.send(req2, HttpResponse.BodyHandlers.ofString());
            if(resp2.statusCode()>=200 && resp2.statusCode()<300){
                JsonNode root = mapper.readTree(resp2.body());
                JsonNode routes = root.path("routes");
                if(routes.isArray() && routes.size()>0){
                    JsonNode r = routes.get(0);
                    double distance = r.path("distance").asDouble(0.0);
                    JsonNode geometry = r.path("geometry");
                    result.put("distance", distance);
                    result.put("geojson", geometry);
                    return result;
                }
            }

        }catch(Exception e){
            // falha, retornamos vazio e calculará com distance 0
            e.printStackTrace();
        }
        result.put("distance", 0.0);
        return result;
    }

}
