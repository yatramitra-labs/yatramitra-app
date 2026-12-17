package com.yatramitra.route.network;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;

/**
 * In-memory road network. Cities are nodes, roads are weighted edges (km).
 * Shortest road path is found with Dijkstra's algorithm, so any two connected cities get a route
 * with the intermediate cities as waypoints.
 * Plain Java on purpose: no framework code, easy to unit test.
 */
public final class RoadGraph {

    public record CityNode(String code, String name, String state, double lat, double lon) {
    }

    public record Road(String from, String to, double km, String highway) {
    }

    /** A path: city codes in order, cumulative km at each city, and the highways used. */
    public record Path(List<String> cityCodes, List<Double> kmFromStart, List<String> highways) {
        public double totalKm() {
            return kmFromStart.get(kmFromStart.size() - 1);
        }
    }

    private record Edge(String to, double km, String highway) {
    }

    private record QueueItem(String code, double km) {
    }

    private final Map<String, CityNode> cities = new LinkedHashMap<>();
    private final Map<String, List<Edge>> adjacency = new HashMap<>();

    public RoadGraph(Collection<CityNode> cityNodes, Collection<Road> roads) {
        for (CityNode c : cityNodes) {
            cities.put(c.code(), c);
            adjacency.put(c.code(), new ArrayList<>());
        }
        for (Road r : roads) {
            if (!cities.containsKey(r.from()) || !cities.containsKey(r.to())) {
                throw new IllegalArgumentException("Road refers to unknown city: " + r);
            }
            adjacency.get(r.from()).add(new Edge(r.to(), r.km(), r.highway()));
            adjacency.get(r.to()).add(new Edge(r.from(), r.km(), r.highway()));
        }
    }

    public Optional<CityNode> city(String code) {
        return Optional.ofNullable(cities.get(code));
    }

    public Collection<CityNode> cities() {
        return Collections.unmodifiableCollection(cities.values());
    }

    public Optional<Path> shortestPath(String from, String to) {
        if (!cities.containsKey(from) || !cities.containsKey(to)) {
            return Optional.empty();
        }
        if (from.equals(to)) {
            return Optional.of(new Path(List.of(from), List.of(0.0), List.of()));
        }
        Map<String, Double> dist = new HashMap<>();
        Map<String, String> previous = new HashMap<>();
        Map<String, String> previousHighway = new HashMap<>();
        PriorityQueue<QueueItem> queue = new PriorityQueue<>((a, b) -> Double.compare(a.km(), b.km()));
        dist.put(from, 0.0);
        queue.add(new QueueItem(from, 0.0));

        while (!queue.isEmpty()) {
            QueueItem current = queue.poll();
            if (current.km() > dist.getOrDefault(current.code(), Double.MAX_VALUE)) {
                continue; // stale queue entry
            }
            if (current.code().equals(to)) {
                break;
            }
            for (Edge e : adjacency.get(current.code())) {
                double candidate = current.km() + e.km();
                if (candidate < dist.getOrDefault(e.to(), Double.MAX_VALUE)) {
                    dist.put(e.to(), candidate);
                    previous.put(e.to(), current.code());
                    previousHighway.put(e.to(), e.highway());
                    queue.add(new QueueItem(e.to(), candidate));
                }
            }
        }
        if (!dist.containsKey(to)) {
            return Optional.empty();
        }
        List<String> codes = new ArrayList<>();
        List<String> highways = new ArrayList<>();
        for (String at = to; at != null; at = previous.get(at)) {
            codes.add(at);
            String hw = previousHighway.get(at);
            if (hw != null && !hw.isBlank() && !highways.contains(hw)) {
                highways.add(hw);
            }
        }
        Collections.reverse(codes);
        Collections.reverse(highways);
        List<Double> km = codes.stream().map(dist::get).toList();
        return Optional.of(new Path(codes, km, highways));
    }

    /** Great-circle distance in km (used as a fallback estimate). */
    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * r * Math.asin(Math.sqrt(a));
    }
}
