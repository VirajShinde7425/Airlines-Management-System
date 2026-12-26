
package com.airline.airline_management.service;

import com.airline.airline_management.dto.AircraftResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AircraftTrackingService {

    private static final String API_URL =
            "https://api.adsb.lol/v2/point/";

    // Cache duration: 60 seconds
    private static final long CACHE_DURATION =
            Duration.ofSeconds(60).toNanos();

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final HttpClient httpClient;

    // In-memory cache
    private final Map<CacheKey, CacheEntry> aircraftCache =
            new HashMap<>();

    public AircraftTrackingService() {

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    
public synchronized List<AircraftResponse> getAircraftNear(
        double latitude,
        double longitude,
        int radius
) {

    long now = System.nanoTime();

    // Remove expired cache entries
    aircraftCache.entrySet().removeIf(
            entry -> now - entry.getValue().cachedAt()
                    >= CACHE_DURATION
    );

    CacheKey cacheKey = new CacheKey(
            latitude,
            longitude,
            radius
    );

    // Check whether valid cached data exists
    CacheEntry cachedEntry = aircraftCache.get(cacheKey);

    if (cachedEntry != null) {

        System.out.println(
                "Aircraft cache HIT: " + cacheKey
        );

        return cachedEntry.aircraft();
    }

    System.out.println(
            "Aircraft cache MISS: " + cacheKey
    );

    // Fetch fresh data from ADS-B API
    List<AircraftResponse> aircraft =
            fetchAircraftFromApi(
                    latitude,
                    longitude,
                    radius
            );

    // Store successful response in cache
    
// Store successful response in cache
List<AircraftResponse> cachedAircraft =
        List.copyOf(aircraft);

// Maximum cache size: 25 entries
if (aircraftCache.size() >= 25) {

    CacheKey oldestKey = null;
    long oldestTime = Long.MAX_VALUE;

    // Find the oldest cache entry
    for (Map.Entry<CacheKey, CacheEntry> entry
            : aircraftCache.entrySet()) {

        if (entry.getValue().cachedAt() < oldestTime) {

            oldestTime = entry.getValue().cachedAt();
            oldestKey = entry.getKey();
        }
    }

    // Remove the oldest entry
    if (oldestKey != null) {
        aircraftCache.remove(oldestKey);

        System.out.println(
                "Removed oldest aircraft cache entry: " + oldestKey
        );
    }
}

aircraftCache.put(
        cacheKey,
        new CacheEntry(
                cachedAircraft,
                System.nanoTime()
        )
);


    return cachedAircraft;
}


    private List<AircraftResponse> fetchAircraftFromApi(
            double latitude,
            double longitude,
            int radius
    ) {

        String apiUrl = API_URL
                + latitude + "/"
                + longitude + "/"
                + radius;

        try {

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl))
                    .timeout(Duration.ofSeconds(20))
                    .header(
                            "User-Agent",
                            "SkyWings-Airline-Management-System"
                    )
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() == 429) {

                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Aircraft tracking API request limit reached."
                );
            }

            if (response.statusCode() != 200) {

                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Aircraft tracking service is unavailable."
                );
            }

            JsonNode root = objectMapper.readTree(response.body());

            JsonNode aircraftArray = root.path("ac");

            List<AircraftResponse> aircraftList =
                    new ArrayList<>();

            if (!aircraftArray.isArray()) {
                return aircraftList;
            }

            for (JsonNode aircraft : aircraftArray) {

                Double lat = getDouble(aircraft, "lat");
                Double lon = getDouble(aircraft, "lon");

                // Ignore aircraft without valid positions
                if (lat == null || lon == null) {
                    continue;
                }

                String lastSeen = getLastSeen(aircraft);

                AircraftResponse aircraftResponse =
                        new AircraftResponse(
                                getText(aircraft, "hex"),
                                getText(aircraft, "flight"),
                                getText(aircraft, "r"),
                                getText(aircraft, "t"),
                                lat,
                                lon,
                                getDouble(aircraft, "alt_baro"),
                                getDouble(aircraft, "gs"),
                                getDouble(aircraft, "track"),
                                lastSeen
                        );

                aircraftList.add(aircraftResponse);
            }

            return aircraftList;

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Aircraft tracking request was interrupted."
            );

        } catch (IOException exception) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to retrieve aircraft information."
            );
        }
    }

    private String getText(JsonNode node, String field) {

        JsonNode value = node.path(field);

        if (value.isMissingNode() || value.isNull()) {
            return null;
        }

        String result = value.asText().trim();

        return result.isEmpty() ? null : result;
    }

    private Double getDouble(JsonNode node, String field) {

        JsonNode value = node.path(field);

        if (!value.isNumber()) {
            return null;
        }

        return value.asDouble();
    }

    private String getLastSeen(JsonNode aircraft) {

        JsonNode seen = aircraft.path("seen_pos");

        if (seen.isMissingNode() || !seen.isNumber()) {
            seen = aircraft.path("seen");
        }

        if (!seen.isNumber()) {
            return "Unknown";
        }

        return seen.asDouble() + " seconds ago";
    }

    // Unique cache key for each location and radius
    private record CacheKey(
            double latitude,
            double longitude,
            int radius
    ) {
    }

    // Cached aircraft data and storage timestamp
    private record CacheEntry(
            List<AircraftResponse> aircraft,
            long cachedAt
    ) {
    }
}
