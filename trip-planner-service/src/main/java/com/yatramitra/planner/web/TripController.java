package com.yatramitra.planner.web;

import com.yatramitra.planner.engine.Meal;
import com.yatramitra.planner.engine.Tier;
import com.yatramitra.planner.engine.TourProfile;
import com.yatramitra.planner.engine.TourType;
import com.yatramitra.planner.engine.TripPlan;
import com.yatramitra.planner.engine.TripPlanner;
import com.yatramitra.planner.engine.VehicleSpec;
import com.yatramitra.planner.engine.VehicleType;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/trips")
public class TripController {

    private static final Logger log = LoggerFactory.getLogger(TripController.class);

    private final TripPlanner planner;
    private final MeterRegistry metrics;

    public TripController(TripPlanner planner, MeterRegistry metrics) {
        this.planner = planner;
        this.metrics = metrics;
    }

    @PostMapping("/plan")
    @Operation(summary = "Create a day-by-day trip plan with budget")
    public TripPlan plan(@Valid @RequestBody PlanRequestDto body) {
        Timer.Sample sample = Timer.start(metrics);
        String outcome = "error";
        try {
            TripPlan plan = planner.plan(body.toPlanRequest());
            outcome = "success";
            log.info("Planned {} trip {} -> {}: {} days, {} km, budget INR {}", body.tourType(), body.fromCity(),
                    body.toCity(), plan.days(), plan.totals().distanceKm(), plan.budget().total());
            return plan;
        } finally {
            // Custom business metric: yatramitra_trip_plans_seconds_count{tour_type="STUDENT",outcome="success"}
            sample.stop(Timer.builder("yatramitra.trip.plans")
                    .description("Time taken to build a trip plan")
                    .tag("tour_type", String.valueOf(body.tourType()))
                    .tag("outcome", outcome)
                    .register(metrics));
        }
    }

    /** Everything the UI needs to draw its option cards. */
    @GetMapping("/options")
    @Operation(summary = "Tour types, vehicles, meals and hotel tiers")
    public Options options() {
        return new Options(
                Arrays.stream(TourType.values()).map(t -> {
                    TourProfile p = TourProfile.of(t);
                    return new TourOption(t, p.label(), p.maxDriveMinutes() / 60.0, p.roomOccupancy());
                }).toList(),
                Arrays.stream(VehicleType.values()).map(v -> {
                    VehicleSpec s = VehicleSpec.of(v);
                    return new VehicleOption(v, s.label(), s.capacity(), s.avgSpeedKmph(), s.fuel());
                }).toList(),
                Arrays.stream(Meal.values()).map(m -> new MealOption(m, m.label())).toList(),
                Arrays.asList(Tier.values()));
    }

    public record Options(List<TourOption> tourTypes, List<VehicleOption> vehicles, List<MealOption> meals, List<Tier> hotelTiers) {
    }

    public record TourOption(TourType type, String label, double maxDriveHoursPerDay, int peoplePerRoom) {
    }

    public record VehicleOption(VehicleType type, String label, int capacity, double avgSpeedKmph, String fuel) {
    }

    public record MealOption(Meal meal, String label) {
    }
}
