package com.yatramitra.planner.web;

import com.yatramitra.planner.engine.Meal;
import com.yatramitra.planner.engine.PlanRequest;
import com.yatramitra.planner.engine.Tier;
import com.yatramitra.planner.engine.TourType;
import com.yatramitra.planner.engine.VehicleType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;

/**
 * JSON body of POST /api/trips/plan. Example:
 * <pre>
 * {
 *   "tourType": "STUDENT", "fromCity": "MUM", "toCity": "HYD", "days": 3,
 *   "startDate": "2027-01-15", "startTime": "05:00", "vehicle": "SCHOOL_BUS", "ownVehicle": false,
 *   "adults": 40, "children": 0, "meals": ["BREAKFAST","LUNCH","SNACKS","DINNER"],
 *   "vegOnly": false, "hotelTier": "BUDGET", "includeReturn": true
 * }
 * </pre>
 */
public record PlanRequestDto(
        @NotNull(message = "Choose a tour type") TourType tourType,
        @NotBlank(message = "Choose where you start") @Size(max = 10) String fromCity,
        @NotBlank(message = "Choose your destination") @Size(max = 10) String toCity,
        @Min(value = 1, message = "At least 1 day") @Max(value = 14, message = "At most 14 days") int days,
        LocalDate startDate,
        LocalTime startTime,
        VehicleType vehicle,
        Boolean ownVehicle,
        @Min(value = 0, message = "Adults cannot be negative") @Max(200) int adults,
        @Min(value = 0, message = "Children cannot be negative") @Max(200) int children,
        Set<Meal> meals,
        Boolean vegOnly,
        Tier hotelTier,
        Boolean includeReturn) {

    public PlanRequest toPlanRequest() {
        return new PlanRequest(
                tourType,
                fromCity,
                toCity,
                days,
                startDate,
                startTime,
                vehicle,
                ownVehicle == null || ownVehicle,
                adults,
                children,
                meals == null || meals.isEmpty() ? EnumSet.noneOf(Meal.class) : EnumSet.copyOf(meals),
                vegOnly != null && vegOnly,
                hotelTier,
                includeReturn == null || includeReturn);
    }
}
