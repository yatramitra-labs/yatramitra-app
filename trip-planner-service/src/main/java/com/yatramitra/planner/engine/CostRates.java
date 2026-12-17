package com.yatramitra.planner.engine;

import java.util.EnumMap;
import java.util.Map;

/**
 * Prices used for the budget. All amounts in INR and approximate; override them in application.yml.
 */
public record CostRates(
        double petrolPerLitre,
        double dieselPerLitre,
        Map<Tier, Map<Meal, Integer>> mealRates,
        double childFactor,
        int minRentalKmPerDay,
        int localKmPerSightseeingDay,
        double bufferPercent) {

    public static CostRates defaults() {
        Map<Tier, Map<Meal, Integer>> rates = new EnumMap<>(Tier.class);
        rates.put(Tier.BUDGET, meals(80, 150, 50, 170));
        rates.put(Tier.STANDARD, meals(130, 260, 90, 290));
        rates.put(Tier.PREMIUM, meals(300, 600, 200, 700));
        return new CostRates(105, 92, rates, 0.6, 250, 40, 10);
    }

    public static Map<Meal, Integer> meals(int breakfast, int lunch, int snacks, int dinner) {
        Map<Meal, Integer> m = new EnumMap<>(Meal.class);
        m.put(Meal.BREAKFAST, breakfast);
        m.put(Meal.LUNCH, lunch);
        m.put(Meal.SNACKS, snacks);
        m.put(Meal.DINNER, dinner);
        return m;
    }

    public double fuelPrice(String fuel) {
        return "PETROL".equals(fuel) ? petrolPerLitre : dieselPerLitre;
    }

    public int mealRate(Tier tier, Meal meal) {
        return mealRates.getOrDefault(tier, mealRates.get(Tier.STANDARD)).getOrDefault(meal, 200);
    }
}
