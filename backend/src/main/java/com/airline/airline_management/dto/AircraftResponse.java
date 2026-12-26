
package com.airline.airline_management.dto;

public record AircraftResponse(
        String hex,
        String callsign,
        String registration,
        String aircraftType,
        Double latitude,
        Double longitude,
        Double altitude,
        Double speed,
        Double heading,
        String lastSeen
) {
}
