package com.yatramitra.route.provider;

import com.yatramitra.route.api.RouteResponse;
import java.util.Optional;

/**
 * Strategy for finding a route. Providers are tried in @Order; the first one that answers wins.
 * Later you can plug in Google Maps / MapmyIndia without touching the controller.
 */
public interface RouteProvider {

    Optional<RouteResponse> find(String fromCode, String toCode);
}
