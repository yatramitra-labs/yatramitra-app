package com.yatramitra.route.api;

import java.util.List;

/**
 * A road route between two cities.
 *
 * @param source GRAPH (from our road network), OSRM (live routing engine) or ESTIMATED (straight-line x road factor)
 * @param waypoints cities along the way, including start and end, with km from start
 */
public record RouteResponse(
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
