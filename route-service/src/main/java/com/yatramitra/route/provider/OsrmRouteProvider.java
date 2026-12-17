package com.yatramitra.route.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.yatramitra.route.api.RouteResponse;
import com.yatramitra.route.network.RoadGraph;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Optional provider that asks a self-hosted OSRM routing engine (OpenStreetMap data) for the real road distance.
 * Disabled by default. Enable with: YATRAMITRA_ROUTE_OSRM_ENABLED=true and YATRAMITRA_ROUTE_OSRM_URL=http://osrm:5000
 * If OSRM is down we log a warning and fall back to the road graph.
 */
@Component
@Order(10)
@ConditionalOnProperty(name = "yatramitra.route.osrm.enabled", havingValue = "true")
public class OsrmRouteProvider implements RouteProvider {

    private static final Logger log = LoggerFactory.getLogger(OsrmRouteProvider.class);

    private final RoadGraph graph;
    private final GraphRouteProvider graphProvider;
    private final RestClient client;

    public OsrmRouteProvider(RoadGraph graph, GraphRouteProvider graphProvider,
                             @Value("${yatramitra.route.osrm.url}") String baseUrl) {
        this.graph = graph;
        this.graphProvider = graphProvider;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @Override
    public Optional<RouteResponse> find(String fromCode, String toCode) {
        var from = graph.city(fromCode);
        var to = graph.city(toCode);
        if (from.isEmpty() || to.isEmpty()) {
            return Optional.empty();
        }
        try {
            String coords = String.format(Locale.ROOT, "%f,%f;%f,%f",
                    from.get().lon(), from.get().lat(), to.get().lon(), to.get().lat());
            JsonNode body = client.get()
                    .uri("/route/v1/driving/{coords}?overview=false", coords)
                    .retrieve()
                    .body(JsonNode.class);
            if (body == null || !"Ok".equals(body.path("code").asText())) {
                return Optional.empty();
            }
            double km = Math.round(body.path("routes").get(0).path("distance").asDouble() / 100.0) / 10.0;
            // Keep the city waypoints from our graph (for meal/fuel/hotel stops), but use OSRM's real distance.
            return graphProvider.find(fromCode, toCode)
                    .map(g -> scale(g, km))
                    .or(() -> Optional.of(new RouteResponse(from.get().code(), from.get().name(), to.get().code(),
                            to.get().name(), km, null, "OSRM", List.of(
                            new RouteResponse.Waypoint(from.get().code(), from.get().name(), 0, from.get().lat(), from.get().lon()),
                            new RouteResponse.Waypoint(to.get().code(), to.get().name(), km, to.get().lat(), to.get().lon())))));
        } catch (Exception e) {
            log.warn("OSRM lookup failed for {} -> {}: {}", fromCode, toCode, e.getMessage());
            return Optional.empty();
        }
    }

    private static RouteResponse scale(RouteResponse graphRoute, double realKm) {
        double factor = graphRoute.distanceKm() == 0 ? 1 : realKm / graphRoute.distanceKm();
        List<RouteResponse.Waypoint> waypoints = graphRoute.waypoints().stream()
                .map(w -> new RouteResponse.Waypoint(w.code(), w.name(), Math.round(w.kmFromStart() * factor * 10) / 10.0,
                        w.lat(), w.lon()))
                .toList();
        return new RouteResponse(graphRoute.fromCode(), graphRoute.fromName(), graphRoute.toCode(), graphRoute.toName(),
                realKm, graphRoute.highway(), "OSRM", waypoints);
    }
}
