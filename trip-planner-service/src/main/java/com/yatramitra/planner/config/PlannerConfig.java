package com.yatramitra.planner.config;

import com.yatramitra.planner.client.PlacesClient;
import com.yatramitra.planner.client.RouteClient;
import com.yatramitra.planner.engine.TripPlanner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class PlannerConfig implements WebMvcConfigurer {

    private final PlannerProperties props;

    public PlannerConfig(PlannerProperties props) {
        this.props = props;
    }

    @Bean
    PlacesClient placesClient(RestClient.Builder builder) {
        return new PlacesClient(restClient(builder, props.getPlacesService()));
    }

    @Bean
    RouteClient routeClient(RestClient.Builder builder) {
        return new RouteClient(restClient(builder, props.getRouteService()));
    }

    @Bean
    TripPlanner tripPlanner(PlacesClient places, RouteClient routes) {
        return new TripPlanner(places, routes, props.getCosts().toCostRates());
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**").allowedOrigins(props.getCorsAllowedOrigins()).allowedMethods("GET", "POST");
    }

    /** Builder from Spring Boot keeps tracing / metrics instrumentation; we only add base URL and timeouts. */
    private static RestClient restClient(RestClient.Builder builder, PlannerProperties.Service service) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(service.getConnectTimeout());
        factory.setReadTimeout(service.getReadTimeout());
        return builder.clone().baseUrl(service.getUrl()).requestFactory(factory).build();
    }
}
