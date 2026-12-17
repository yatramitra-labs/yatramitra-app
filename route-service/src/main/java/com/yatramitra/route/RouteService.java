package com.yatramitra.route;

import com.yatramitra.route.api.RouteResponse;
import com.yatramitra.route.common.NotFoundException;
import com.yatramitra.route.network.RoadGraph;
import com.yatramitra.route.provider.RouteProvider;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class RouteService {

    private final List<RouteProvider> providers; // injected in @Order order
    private final RoadGraph graph;

    public RouteService(List<RouteProvider> providers, RoadGraph graph) {
        this.providers = providers;
        this.graph = graph;
    }

    public RouteResponse route(String fromCode, String toCode) {
        String from = fromCode.trim().toUpperCase();
        String to = toCode.trim().toUpperCase();
        if (graph.city(from).isEmpty()) {
            throw new NotFoundException("Unknown city: " + fromCode);
        }
        if (graph.city(to).isEmpty()) {
            throw new NotFoundException("Unknown city: " + toCode);
        }
        if (from.equals(to)) {
            throw new IllegalArgumentException("From and To must be different cities");
        }
        for (RouteProvider provider : providers) {
            var result = provider.find(from, to);
            if (result.isPresent()) {
                return result.get();
            }
        }
        throw new NotFoundException("No route found from " + fromCode + " to " + toCode);
    }

    public List<RoadGraph.CityNode> cities() {
        return List.copyOf(graph.cities());
    }
}
