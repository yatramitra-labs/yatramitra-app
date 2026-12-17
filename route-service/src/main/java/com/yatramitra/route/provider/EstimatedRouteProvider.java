package com.yatramitra.route.provider;

import com.yatramitra.route.api.RouteResponse;
import com.yatramitra.route.network.RoadGraph;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Last-resort fallback: straight-line distance multiplied by a road winding factor. */
@Component
@Order(100)
public class EstimatedRouteProvider implements RouteProvider {

    private final RoadGraph graph;
    private final double roadFactor;

    public EstimatedRouteProvider(RoadGraph graph, @Value("${yatramitra.route.road-factor:1.3}") double roadFactor) {
        this.graph = graph;
        this.roadFactor = roadFactor;
    }

    @Override
    public Optional<RouteResponse> find(String fromCode, String toCode) {
        var from = graph.city(fromCode);
        var to = graph.city(toCode);
        if (from.isEmpty() || to.isEmpty()) {
            return Optional.empty();
        }
        var a = from.get();
        var b = to.get();
        double km = Math.round(RoadGraph.haversineKm(a.lat(), a.lon(), b.lat(), b.lon()) * roadFactor * 10) / 10.0;
        return Optional.of(new RouteResponse(a.code(), a.name(), b.code(), b.name(), km, null, "ESTIMATED", List.of(
                new RouteResponse.Waypoint(a.code(), a.name(), 0, a.lat(), a.lon()),
                new RouteResponse.Waypoint(b.code(), b.name(), km, b.lat(), b.lon()))));
    }
}
