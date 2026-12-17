package com.yatramitra.planner.engine;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

public record PlanRequest(
        TourType tourType,
        String fromCity,
        String toCity,
        int days,
        LocalDate startDate,
        LocalTime startTime,
        VehicleType vehicle,
        boolean ownVehicle,
        int adults,
        int children,
        Set<Meal> meals,
        boolean vegOnly,
        Tier hotelTier,
        boolean includeReturn) {

    public int travellers() {
        return adults + children;
    }
}
