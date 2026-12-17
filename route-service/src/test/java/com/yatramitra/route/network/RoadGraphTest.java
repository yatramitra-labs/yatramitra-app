package com.yatramitra.route.network;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class RoadGraphTest {

    private final RoadGraph graph = new RoadGraph(
            List.of(
                    new RoadGraph.CityNode("A", "Alpha", "S", 0, 0),
                    new RoadGraph.CityNode("B", "Beta", "S", 0, 1),
                    new RoadGraph.CityNode("C", "Gamma", "S", 0, 2),
                    new RoadGraph.CityNode("D", "Delta", "S", 5, 5)),
            List.of(
                    new RoadGraph.Road("A", "B", 100, "NH1"),
                    new RoadGraph.Road("B", "C", 50, "NH2"),
                    new RoadGraph.Road("A", "C", 200, null)));

    @Test
    void picksShortestPathThroughWaypoint() {
        var path = graph.shortestPath("A", "C").orElseThrow();
        assertThat(path.cityCodes()).containsExactly("A", "B", "C");
        assertThat(path.kmFromStart()).containsExactly(0.0, 100.0, 150.0);
        assertThat(path.highways()).containsExactly("NH1", "NH2");
    }

    @Test
    void worksInReverse() {
        var path = graph.shortestPath("C", "A").orElseThrow();
        assertThat(path.cityCodes()).containsExactly("C", "B", "A");
        assertThat(path.totalKm()).isEqualTo(150.0);
    }

    @Test
    void disconnectedCityHasNoPath() {
        assertThat(graph.shortestPath("A", "D")).isEmpty();
    }
}
