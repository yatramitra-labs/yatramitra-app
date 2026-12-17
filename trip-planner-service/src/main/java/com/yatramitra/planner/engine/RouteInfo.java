package com.yatramitra.planner.engine;

import java.util.List;

/** A road route from route-service. Waypoints include start and end cities. */
public record RouteInfo(
        String fromCode,
        String fromName,
        String toCode,
        String toName,
        double distanceKm,
        String highway,
        String source,
        List<Waypoint> waypoints) {

    public record Waypoint(String code, String name, double kmFromStart, double lat, double lon) {
    }
}
