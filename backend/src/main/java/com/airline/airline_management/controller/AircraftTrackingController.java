
package com.airline.airline_management.controller;

import com.airline.airline_management.dto.AircraftResponse;
import com.airline.airline_management.service.AircraftTrackingService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;

@RestController
@RequestMapping("/api/tracking")
public class AircraftTrackingController {

    private final AircraftTrackingService aircraftTrackingService;

    public AircraftTrackingController(
            AircraftTrackingService aircraftTrackingService
    ) {
        this.aircraftTrackingService = aircraftTrackingService;
    }

    @GetMapping("/nearby")
    public ResponseEntity<List<AircraftResponse>> getNearbyAircraft(
            @RequestParam double lat,
            @RequestParam double lon,
            @RequestParam(defaultValue = "100") int radius
    ) {

        if (lat < -90 || lat > 90) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Latitude must be between -90 and 90."
            );
        }

        if (lon < -180 || lon > 180) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Longitude must be between -180 and 180."
            );
        }

        if (radius < 1 || radius > 250) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Radius must be between 1 and 250 nautical miles."
            );
        }

        List<AircraftResponse> aircraft =
                aircraftTrackingService.getAircraftNear(
                        lat,
                        lon,
                        radius
                );

        return ResponseEntity.ok(aircraft);
    }
}
