package com.yatramitra.planner.engine;

/** Port to the route-service. */
public interface RouteFinder {

    RouteInfo route(String fromCode, String toCode);
}
