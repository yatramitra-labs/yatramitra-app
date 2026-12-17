package com.yatramitra.planner.config;

import com.yatramitra.planner.engine.CostRates;
import com.yatramitra.planner.engine.Meal;
import com.yatramitra.planner.engine.Tier;
import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** All settings under "yatramitra:" in application.yml. Every value can be overridden with an env variable. */
@ConfigurationProperties(prefix = "yatramitra")
public class PlannerProperties {

    private final Service placesService = new Service("http://localhost:8081");
    private final Service routeService = new Service("http://localhost:8082");
    private final Costs costs = new Costs();
    private String[] corsAllowedOrigins = {"http://localhost:5173"};

    public Service getPlacesService() { return placesService; }
    public Service getRouteService() { return routeService; }
    public Costs getCosts() { return costs; }
    public String[] getCorsAllowedOrigins() { return corsAllowedOrigins; }
    public void setCorsAllowedOrigins(String[] corsAllowedOrigins) { this.corsAllowedOrigins = corsAllowedOrigins; }

    public static class Service {
        private String url;
        private Duration connectTimeout = Duration.ofSeconds(2);
        private Duration readTimeout = Duration.ofSeconds(5);

        public Service(String url) { this.url = url; }

        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
        public Duration getConnectTimeout() { return connectTimeout; }
        public void setConnectTimeout(Duration connectTimeout) { this.connectTimeout = connectTimeout; }
        public Duration getReadTimeout() { return readTimeout; }
        public void setReadTimeout(Duration readTimeout) { this.readTimeout = readTimeout; }
    }

    public static class Costs {
        private double petrolPerLitre = 105;
        private double dieselPerLitre = 92;
        private double childFactor = 0.6;
        private int minRentalKmPerDay = 250;
        private int localKmPerSightseeingDay = 40;
        private double bufferPercent = 10;
        private Map<Tier, Map<Meal, Integer>> mealRates = new EnumMap<>(CostRates.defaults().mealRates());

        public CostRates toCostRates() {
            Map<Tier, Map<Meal, Integer>> rates = new EnumMap<>(CostRates.defaults().mealRates());
            rates.putAll(mealRates);
            return new CostRates(petrolPerLitre, dieselPerLitre, rates, childFactor, minRentalKmPerDay,
                    localKmPerSightseeingDay, bufferPercent);
        }

        public double getPetrolPerLitre() { return petrolPerLitre; }
        public void setPetrolPerLitre(double v) { this.petrolPerLitre = v; }
        public double getDieselPerLitre() { return dieselPerLitre; }
        public void setDieselPerLitre(double v) { this.dieselPerLitre = v; }
        public double getChildFactor() { return childFactor; }
        public void setChildFactor(double v) { this.childFactor = v; }
        public int getMinRentalKmPerDay() { return minRentalKmPerDay; }
        public void setMinRentalKmPerDay(int v) { this.minRentalKmPerDay = v; }
        public int getLocalKmPerSightseeingDay() { return localKmPerSightseeingDay; }
        public void setLocalKmPerSightseeingDay(int v) { this.localKmPerSightseeingDay = v; }
        public double getBufferPercent() { return bufferPercent; }
        public void setBufferPercent(double v) { this.bufferPercent = v; }
        public Map<Tier, Map<Meal, Integer>> getMealRates() { return mealRates; }
        public void setMealRates(Map<Tier, Map<Meal, Integer>> mealRates) { this.mealRates = mealRates; }
    }
}
