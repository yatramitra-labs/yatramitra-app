package com.yatramitra.planner.engine;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Port to the places-service. The engine never knows whether data comes over HTTP, a DB or a test. */
public interface PlaceCatalog {

    List<PlaceInfo> find(Collection<String> cityCodes, Collection<String> kinds, TourType tourType);

    Optional<CityInfo> city(String code);
}
