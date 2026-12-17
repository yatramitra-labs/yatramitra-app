package com.yatramitra.planner.client;

import com.yatramitra.planner.engine.PlanningException;
import com.yatramitra.planner.engine.RouteFinder;
import com.yatramitra.planner.engine.RouteInfo;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** HTTP adapter for route-service. A route is required, so failures become a 503 for the caller. */
public class RouteClient implements RouteFinder {

    private final RestClient http;

    public RouteClient(RestClient http) {
        this.http = http;
    }

    @Override
    public RouteInfo route(String fromCode, String toCode) {
        try {
            RouteInfo route = http.get()
                    .uri(b -> b.path("/api/routes").queryParam("from", fromCode).queryParam("to", toCode).build())
                    .retrieve()
                    .body(RouteInfo.class);
            if (route == null || route.waypoints() == null || route.waypoints().size() < 2) {
                throw new PlanningException("No road route found from " + fromCode + " to " + toCode);
            }
            return route;
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND || e.getStatusCode() == HttpStatus.BAD_REQUEST) {
                throw new PlanningException("No road route found from " + fromCode + " to " + toCode);
            }
            throw new DependencyUnavailableException("route-service", e);
        } catch (RestClientException e) {
            throw new DependencyUnavailableException("route-service", e);
        }
    }
}
