package com.yatramitra.route.network;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

/** Loads the road network JSON (cities + roads) once at startup. */
@Configuration
public class RoadNetworkConfig {

    private static final Logger log = LoggerFactory.getLogger(RoadNetworkConfig.class);

    public record NetworkFile(List<RoadGraph.CityNode> cities, List<RoadGraph.Road> roads) {
    }

    @Bean
    RoadGraph roadGraph(ObjectMapper mapper,
                        @Value("${yatramitra.road-network:classpath:data/road-network.json}") Resource file) throws IOException {
        try (InputStream in = file.getInputStream()) {
            NetworkFile network = mapper.readValue(in, NetworkFile.class);
            RoadGraph graph = new RoadGraph(network.cities(), network.roads());
            log.info("Road network loaded: {} cities, {} roads", network.cities().size(), network.roads().size());
            return graph;
        }
    }
}
