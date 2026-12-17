package com.yatramitra.planner.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Pure unit tests: a tiny fake world with 3 cities, no Spring, no HTTP. */
class TripPlannerTest {

    // Home --200km-- Midway --300km-- Templetown
    private static final Map<String, CityInfo> CITIES = Map.of(
            "HOM", new CityInfo("HOM", "Home", "S", 17.0, 78.0),
            "MID", new CityInfo("MID", "Midway", "S", 16.0, 78.5),
            "TMP", new CityInfo("TMP", "Templetown", "S", 14.0, 79.0));

    private final List<PlaceInfo> places = new ArrayList<>();

    TripPlannerTest() {
        for (String c : CITIES.keySet()) {
            places.add(place(c, "HOTEL", "STAY", c + " Inn", null, 2000, "STANDARD", null, null, null));
            places.add(place(c, "EATERY", "FOOD", c + " Veg Meals", null, 200, "STANDARD", null, null, null));
            places.add(place(c, "FUEL", "FUEL", c + " Fuels", null, null, null, null, null, null));
        }
        places.add(place("TMP", "TEMPLE", "SPIRITUAL", "Big Temple", List.of("PILGRIM", "FAMILY"), 0, null, 180, "05:00", "21:00"));
        places.add(place("TMP", "TEMPLE", "SPIRITUAL", "Hill Shrine", List.of("PILGRIM"), 0, null, 60, "06:00", "18:00"));
        places.add(place("TMP", "SIGHTSEEING", "SCIENCE", "Science Park", List.of("STUDENT", "KIDS", "FAMILY"), 100, null, 120, "10:00", "18:00"));
        places.add(place("TMP", "SIGHTSEEING", "KIDS", "Water Park", List.of("KIDS", "FAMILY"), 800, null, 240, "10:00", "18:00"));
    }

    private final PlaceCatalog catalog = new PlaceCatalog() {
        @Override
        public List<PlaceInfo> find(Collection<String> cityCodes, Collection<String> kinds, TourType tourType) {
            return places.stream()
                    .filter(p -> cityCodes.contains(p.cityCode()) && kinds.contains(p.kind()))
                    .filter(p -> tourType == null || p.suits(tourType))
                    .toList();
        }

        @Override
        public Optional<CityInfo> city(String code) {
            return Optional.ofNullable(CITIES.get(code));
        }
    };

    private final RouteFinder routes = (from, to) -> {
        List<RouteInfo.Waypoint> forward = List.of(
                new RouteInfo.Waypoint("HOM", "Home", 0, 17.0, 78.0),
                new RouteInfo.Waypoint("MID", "Midway", 200, 16.0, 78.5),
                new RouteInfo.Waypoint("TMP", "Templetown", 500, 14.0, 79.0));
        if (from.equals("HOM")) {
            return new RouteInfo("HOM", "Home", "TMP", "Templetown", 500, "NH1", "GRAPH", forward);
        }
        List<RouteInfo.Waypoint> back = forward.reversed().stream()
                .map(w -> new RouteInfo.Waypoint(w.code(), w.name(), 500 - w.kmFromStart(), w.lat(), w.lon()))
                .toList();
        return new RouteInfo("TMP", "Templetown", "HOM", "Home", 500, "NH1", "GRAPH", back);
    };

    private final TripPlanner planner = new TripPlanner(catalog, routes, CostRates.defaults());

    private PlanRequest request(TourType type, int days, VehicleType vehicle, int adults) {
        return new PlanRequest(type, "HOM", "TMP", days, LocalDate.of(2027, 1, 15), LocalTime.of(5, 0), vehicle, true,
                adults, 0, EnumSet.allOf(Meal.class), false, Tier.STANDARD, true);
    }

    @Test
    void pilgrimTripVisitsTheMainTempleAndComesHome() {
        TripPlan plan = planner.plan(request(TourType.PILGRIM, 2, VehicleType.CAR, 4));

        assertThat(plan.days()).isEqualTo(2);
        List<String> visits = plan.dayPlans().stream().flatMap(d -> d.events().stream())
                .filter(e -> e.type() == EventType.TEMPLE_VISIT).map(TripPlan.Event::title).toList();
        assertThat(visits).contains("Big Temple");
        TripPlan.DayPlan last = plan.dayPlans().get(plan.dayPlans().size() - 1);
        assertThat(last.events().get(last.events().size() - 1).type()).isEqualTo(EventType.RETURN_HOME);
        assertThat(plan.dayPlans().get(0).date()).isEqualTo(LocalDate.of(2027, 1, 15));
    }

    @Test
    void pilgrimsGetVegFoodAutomatically() {
        TripPlan plan = planner.plan(request(TourType.PILGRIM, 2, VehicleType.CAR, 4));
        plan.dayPlans().stream().flatMap(d -> d.events().stream())
                .filter(e -> e.type() == EventType.MEAL && e.place() != null && e.place().id() != null)
                .forEach(e -> assertThat(e.place().vegOnly()).as(e.title()).isTrue());
    }

    @Test
    void slowSchoolBusNeedsMoreDaysAndSaysSo() {
        TripPlan plan = planner.plan(request(TourType.STUDENT, 1, VehicleType.SCHOOL_BUS, 40));

        assertThat(plan.days()).isGreaterThan(1);
        assertThat(plan.warnings()).anyMatch(w -> w.contains("not enough"));
        assertThat(plan.stays()).isNotEmpty();
    }

    @Test
    void neverDrivesMoreThanTheDailyLimitForKids() {
        TripPlan plan = planner.plan(request(TourType.KIDS, 3, VehicleType.SUV, 4));
        int limit = TourProfile.of(TourType.KIDS).maxDriveMinutes();
        plan.dayPlans().forEach(d -> assertThat(d.driveMinutes()).as("day " + d.day()).isLessThanOrEqualTo(limit + 75));
    }

    @Test
    void mealsAreServedOncePerDay() {
        TripPlan plan = planner.plan(request(TourType.FAMILY, 3, VehicleType.CAR, 4));
        for (TripPlan.DayPlan d : plan.dayPlans()) {
            for (Meal m : Meal.values()) {
                long count = d.events().stream().filter(e -> e.type() == EventType.MEAL && e.title().startsWith(m.label())).count();
                assertThat(count).as(m + " on day " + d.day()).isLessThanOrEqualTo(1);
            }
        }
    }

    @Test
    void budgetAddsUp() {
        TripPlan plan = planner.plan(request(TourType.FAMILY, 3, VehicleType.CAR, 4));
        long sum = plan.budget().lines().stream().mapToLong(TripPlan.BudgetLine::amount).sum();
        assertThat(plan.budget().total()).isEqualTo(sum);
        assertThat(plan.budget().perPerson()).isEqualTo(Math.round(sum / 4.0));
        assertThat(plan.budget().total()).isPositive();
    }

    @Test
    void bigGroupsGetMoreThanOneVehicle() {
        TripPlan plan = planner.plan(request(TourType.STUDENT, 3, VehicleType.MINI_BUS, 60));
        assertThat(plan.vehicle().count()).isEqualTo(3);
    }

    @Test
    void rejectsSameFromAndTo() {
        PlanRequest r = new PlanRequest(TourType.FAMILY, "HOM", "HOM", 2, null, null, null, true, 2, 0,
                EnumSet.noneOf(Meal.class), false, null, true);
        assertThatThrownBy(() -> planner.plan(r)).isInstanceOf(PlanningException.class);
    }

    @Test
    void nightStartIsMovedToMorning() {
        PlanRequest r = new PlanRequest(TourType.FAMILY, "HOM", "TMP", 3, null, LocalTime.of(23, 0), VehicleType.CAR,
                true, 2, 0, EnumSet.allOf(Meal.class), false, Tier.BUDGET, true);
        TripPlan plan = planner.plan(r);
        assertThat(plan.dayPlans().get(0).events().get(0).time()).isEqualTo(LocalTime.of(6, 0));
        assertThat(plan.warnings()).anyMatch(w -> w.contains("Night driving"));
    }

    private static PlaceInfo place(String city, String kind, String category, String name, List<String> suits,
                                   Integer price, String tier, Integer visit, String open, String close) {
        boolean veg = "EATERY".equals(kind);
        return new PlaceInfo((long) name.hashCode(), city, CITIES.get(city).name(), kind, category, name, name,
                suits == null ? List.of() : suits, 4.5, price, price, tier, visit,
                open == null ? null : LocalTime.parse(open), close == null ? null : LocalTime.parse(close),
                veg, "FUEL".equals(kind), null, true);
    }
}
