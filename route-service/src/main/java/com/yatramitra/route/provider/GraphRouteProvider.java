package com.yatramitra.route.provider;

import com.yatramitra.route.api.RouteResponse;
import com.yatramitra.route.network.RoadGraph;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Default provider: shortest path over our own road network. */
@Component
@Order(20)
public class GraphRouteProvider implements RouteProvider {

    private final RoadGraph graph;

    public GraphRouteProvider(RoadGraph graph) {
        this.graph = graph;
    }

    @Override
    public Optional<RouteResponse> find(String fromCode, String toCode) {
        return graph.shortestPath(fromCode, toCode).map(path -> {
            List<RouteResponse.Waypoint> waypoints = new ArrayList<>();
            for (int i = 0; i < path.cityCodes().size(); i++) {
                RoadGraph.CityNode c = graph.city(path.cityCodes().get(i)).orElseThrow();
                waypoints.add(new RouteResponse.Waypoint(c.code(), c.name(), Math.round(path.kmFromStart().get(i) * 10) / 10.0,
                        c.lat(), c.lon()));
            }
            RouteResponse.Waypoint first = waypoints.get(0);
            RouteResponse.Waypoint last = waypoints.get(waypoints.size() - 1);
            String highway = path.highways().isEmpty() ? null : String.join(" / ", path.highways());
            return new RouteResponse(first.code(), first.name(), last.code(), last.name(),
                    Math.round(path.totalKm() * 10) / 10.0, highway, "GRAPH", waypoints);
        });
    }
}
