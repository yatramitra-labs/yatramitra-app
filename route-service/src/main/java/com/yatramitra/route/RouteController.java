package com.yatramitra.route;

import com.yatramitra.route.api.RouteResponse;
import com.yatramitra.route.network.RoadGraph;
import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/routes")
public class RouteController {

    private final RouteService service;

    public RouteController(RouteService service) {
        this.service = service;
    }

    /** Example: GET /api/routes?from=MUM&to=HYD */
    @GetMapping
    @Operation(summary = "Road route between two cities with waypoints")
    public RouteResponse route(@RequestParam String from, @RequestParam String to) {
        return service.route(from, to);
    }

    @GetMapping("/cities")
    @Operation(summary = "Cities known to the road network")
    public List<RoadGraph.CityNode> cities() {
        return service.cities();
    }
}
