package com.ecorota.carbon.controller;

import com.ecorota.carbon.model.CalculateRequest;
import com.ecorota.carbon.model.CalculateResponse;
import com.ecorota.carbon.service.RouteService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class RouteController {

    private final RouteService routeService;

    public RouteController(RouteService routeService) {
        this.routeService = routeService;
    }

    @PostMapping("/calculate")
    public ResponseEntity<CalculateResponse> calculate(@Validated @RequestBody CalculateRequest request) {
        CalculateResponse response = routeService.calculate(request);
        return ResponseEntity.ok(response);
    }
}
