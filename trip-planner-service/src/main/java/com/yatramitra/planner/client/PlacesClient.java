package com.yatramitra.planner.client;

import com.yatramitra.planner.engine.CityInfo;
import com.yatramitra.planner.engine.PlaceCatalog;
import com.yatramitra.planner.engine.PlaceInfo;
import com.yatramitra.planner.engine.TourType;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * HTTP adapter for places-service.
 * City lookups are required (no city = no plan). Place searches degrade gracefully: if places-service is slow or
 * down we return an empty list and the planner shows generic stops instead of failing the whole request.
 */
public class PlacesClient implements PlaceCatalog {

    private static final Logger log = LoggerFactory.getLogger(PlacesClient.class);

    private final RestClient http;

    public PlacesClient(RestClient http) {
        this.http = http;
    }

    record CityResponse(String code, String name, String state, double latitude, double longitude,
                        String description, boolean destination) {
    }

    @Override
    public List<PlaceInfo> find(Collection<String> cityCodes, Collection<String> kinds, TourType tourType) {
        try {
            PlaceInfo[] result = http.get()
                    .uri(b -> {
                        b.path("/api/places")
                                .queryParam("cities", String.join(",", cityCodes))
                                .queryParam("kinds", String.join(",", kinds));
                        if (tourType != null) {
                            b.queryParam("tourType", tourType.name());
                        }
                        return b.build();
                    })
                    .retrieve()
                    .body(PlaceInfo[].class);
            return result == null ? List.of() : Arrays.asList(result);
        } catch (RestClientException e) {
            log.warn("places-service search failed, continuing with generic stops: {}", e.getMessage());
            return List.of();
        }
    }

    @Override
    public Optional<CityInfo> city(String code) {
        try {
            CityResponse c = http.get().uri("/api/places/cities/{code}", code).retrieve().body(CityResponse.class);
            return Optional.ofNullable(c).map(x -> new CityInfo(x.code(), x.name(), x.state(), x.latitude(), x.longitude()));
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                return Optional.empty();
            }
            throw new DependencyUnavailableException("places-service", e);
        } catch (RestClientException e) {
            throw new DependencyUnavailableException("places-service", e);
        }
    }
}
