package com.yatramitra.planner.engine;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The heart of YatraMitra: turns a {@link PlanRequest} into a day-by-day {@link TripPlan} with budget.
 *
 * <p>How it works (simple version):
 * <ol>
 *   <li>Drive simulation: we "drive" the route minute by minute in big steps. The next stop is whichever comes
 *       first: a meal time, a tea break, a fuel stop, a waypoint city, the daily driving limit or the destination.</li>
 *   <li>When the daily limit is reached we stay overnight in the nearest sensible city on the route.</li>
 *   <li>At the destination we fill the free time with the best places for this tour type,
 *       respecting opening hours and meal times.</li>
 *   <li>The return journey is placed at the end of the trip. If the chosen number of days is too short,
 *       we try one more day until it fits, and add a warning.</li>
 * </ol>
 * Time is kept as "minutes since Day 1, 00:00" so day boundaries are easy to compute.
 */
public class TripPlanner {

    static final int DAY = 24 * 60;
    static final int MAX_DAYS = 14;
    static final int MIN_STAY_MINUTES = 120;
    /** A trip should leave at least this much sightseeing time at the destination. */
    static final int MIN_SIGHTSEEING_MINUTES = 240;
    /** A roadside stop farther than this from a town gets a generic highway name. */
    static final int NEAR_TOWN_KM = 30;
    static final double INF = Double.MAX_VALUE;

    private final PlaceCatalog catalog;
    private final RouteFinder routes;
    private final CostRates rates;

    public TripPlanner(PlaceCatalog catalog, RouteFinder routes, CostRates rates) {
        this.catalog = catalog;
        this.routes = routes;
        this.rates = rates;
    }

    public TripPlan plan(PlanRequest raw) {
        PlanRequest req = normalize(raw);
        Context ctx = prepare(req);
        if (raw.startTime() != null && !raw.startTime().equals(req.startTime())) {
            ctx.warnings().add("Night driving is not planned for safety, so the journey starts at "
                    + req.startTime() + " instead of " + raw.startTime() + ".");
        }
        for (int days = req.days(); days <= MAX_DAYS; days++) {
            Build build = new Build(ctx, days);
            if (build.run()) {
                return build.toPlan();
            }
        }
        throw new PlanningException("This trip needs more than " + MAX_DAYS
                + " days with the selected vehicle. Try a faster vehicle or a nearer destination.");
    }

    // ------------------------------------------------------------------------------------------------
    // Request normalisation and data loading
    // ------------------------------------------------------------------------------------------------

    private PlanRequest normalize(PlanRequest r) {
        if (r.tourType() == null) {
            throw new PlanningException("Please choose a tour type");
        }
        if (r.fromCity() == null || r.toCity() == null || r.fromCity().isBlank() || r.toCity().isBlank()) {
            throw new PlanningException("Please choose both From and To cities");
        }
        String from = r.fromCity().trim().toUpperCase(Locale.ROOT);
        String to = r.toCity().trim().toUpperCase(Locale.ROOT);
        if (from.equals(to)) {
            throw new PlanningException("From and To cities must be different");
        }
        if (r.days() < 1 || r.days() > MAX_DAYS) {
            throw new PlanningException("Days must be between 1 and " + MAX_DAYS);
        }
        int adults = Math.max(0, r.adults());
        int children = Math.max(0, r.children());
        if (adults + children < 1) {
            throw new PlanningException("Add at least one traveller");
        }
        if (adults + children > 200) {
            throw new PlanningException("For groups above 200 people please split into smaller groups");
        }
        TourProfile profile = TourProfile.of(r.tourType());
        LocalTime defaultStart = LocalTime.of(profile.dayStart() / 60, profile.dayStart() % 60);
        LocalTime start = r.startTime() != null ? r.startTime() : defaultStart;
        int startMinute = start.getHour() * 60 + start.getMinute();
        if (startMinute < 4 * 60 || startMinute > profile.latestDriveEnd() - 60) {
            start = defaultStart; // no night driving
        }
        VehicleType vehicle = r.vehicle() != null ? r.vehicle() : autoVehicle(adults + children);
        Set<Meal> meals = r.meals() == null ? EnumSet.noneOf(Meal.class)
                : (r.meals().isEmpty() ? EnumSet.noneOf(Meal.class) : EnumSet.copyOf(r.meals()));
        Tier tier = r.hotelTier() != null ? r.hotelTier() : Tier.STANDARD;
        return new PlanRequest(r.tourType(), from, to, r.days(), r.startDate(), start, vehicle, r.ownVehicle(),
                adults, children, meals, r.vegOnly() || profile.forceVeg(), tier, r.includeReturn());
    }

    private static VehicleType autoVehicle(int people) {
        if (people <= 4) return VehicleType.CAR;
        if (people <= 7) return VehicleType.SUV;
        if (people <= 12) return VehicleType.TEMPO_TRAVELLER;
        if (people <= 26) return VehicleType.MINI_BUS;
        return VehicleType.SCHOOL_BUS;
    }

    private Context prepare(PlanRequest req) {
        CityInfo from = catalog.city(req.fromCity())
                .orElseThrow(() -> new PlanningException("Unknown city: " + req.fromCity()));
        CityInfo to = catalog.city(req.toCity())
                .orElseThrow(() -> new PlanningException("Unknown city: " + req.toCity()));
        RouteInfo onward = routes.route(from.code(), to.code());
        RouteInfo back = req.includeReturn() ? routes.route(to.code(), from.code()) : null;

        Set<String> stopCities = new LinkedHashSet<>();
        onward.waypoints().forEach(w -> stopCities.add(w.code()));
        if (back != null) {
            back.waypoints().forEach(w -> stopCities.add(w.code()));
        }
        Map<String, List<PlaceInfo>> services = new HashMap<>();
        for (PlaceInfo p : catalog.find(stopCities, List.of("HOTEL", "EATERY", "FUEL"), null)) {
            services.computeIfAbsent(p.cityCode() + "|" + p.kind(), k -> new ArrayList<>()).add(p);
        }

        TourProfile profile = TourProfile.of(req.tourType());
        List<PlaceInfo> attractions = catalog.find(List.of(to.code()), List.of("SIGHTSEEING", "TEMPLE"), req.tourType());
        List<PlaceInfo> businessHubs = attractions.stream().filter(p -> "BUSINESS".equals(p.category())).toList();
        List<PlaceInfo> pool = new ArrayList<>(attractions.stream()
                .filter(p -> p.suits(req.tourType()))
                .filter(p -> !"BUSINESS".equals(p.category()))
                .toList());
        pool.sort(Comparator.comparingDouble((PlaceInfo p) -> score(p, profile)).reversed()
                .thenComparing(PlaceInfo::name));

        VehicleSpec vehicle = VehicleSpec.of(req.vehicle());
        int vehicleCount = (int) Math.ceil(req.travellers() / (double) vehicle.capacity());

        List<String> warnings = new ArrayList<>();
        if ("ESTIMATED".equals(onward.source())) {
            warnings.add("Road distance is estimated from the straight-line distance; the real road may be longer.");
        }
        if (services.isEmpty()) {
            warnings.add("Live hotel / restaurant data is not available right now, so generic stops are shown.");
        }
        if (pool.isEmpty() && !(req.tourType() == TourType.BUSINESS && !businessHubs.isEmpty())) {
            warnings.add("We don't have sightseeing data for " + to.name() + " yet; free time is left for you to explore.");
        }
        return new Context(req, profile, vehicle, vehicleCount, from, to, onward, back, services, pool,
                businessHubs, warnings);
    }

    private static double score(PlaceInfo p, TourProfile profile) {
        double s = p.ratingOrDefault();
        int rank = p.category() == null ? -1 : profile.preferredCategories().indexOf(p.category());
        if (rank >= 0) {
            s += 3 + (profile.preferredCategories().size() - rank) * 0.5; // earlier in the list = stronger preference
        }
        if (profile.type() == TourType.PILGRIM && "TEMPLE".equals(p.kind())) {
            s += 3;
        }
        return s;
    }

    record Context(
            PlanRequest req,
            TourProfile profile,
            VehicleSpec vehicle,
            int vehicleCount,
            CityInfo from,
            CityInfo to,
            RouteInfo onward,
            RouteInfo back,
            Map<String, List<PlaceInfo>> services,
            List<PlaceInfo> attractions,
            List<PlaceInfo> businessHubs,
            List<String> warnings) {
    }

    // ------------------------------------------------------------------------------------------------
    // One planning attempt for a fixed number of days
    // ------------------------------------------------------------------------------------------------

    /** Mutable event used while building; converted to an immutable TripPlan.Event at the end. */
    static final class Ev {
        double start;
        double end;
        EventType type;
        String title;
        String detail;
        String location;
        Double km;
        long cost;
        String costKey; // FOOD, STAY, TICKETS (vehicle costs are computed separately)
        PlaceInfo place;
        List<PlaceInfo> options;
        double driveKm;     // highway km for DRIVE events
        double driveMin;
        boolean local;      // local transfer inside the destination city
        boolean returnLeg;
    }

    record LegResult(double start, double end) {
    }

    record Pass(int wpIndex, double km, double t, int eventIndex, double segKm, double segT,
                double lastFuelKm, Set<Meal> mealsDone) {
    }

    record Night(int day, String cityCode, String cityName, PlaceInfo hotel, int rooms, long pricePerRoom) {
    }

    final class Build {
        private final Context ctx;
        private final PlanRequest req;
        private final TourProfile profile;
        private final int days;
        private final List<Ev> events = new ArrayList<>();
        private final Map<Integer, Set<Meal>> mealsDone = new HashMap<>();
        private final List<Night> nights = new ArrayList<>();
        private final Set<PlaceInfo> visited = new HashSet<>();
        private final Set<Integer> sightseeingDays = new HashSet<>();
        private final Map<PlaceInfo, Integer> used = new HashMap<>();
        private double windowMinutes;
        private boolean onReturnLeg;

        Build(Context ctx, int days) {
            this.ctx = ctx;
            this.req = ctx.req();
            this.profile = ctx.profile();
            this.days = days;
        }

        boolean run() {
            double startAbs = req.startTime().getHour() * 60 + req.startTime().getMinute();
            Ev start = add(startAbs, startAbs, EventType.START, "Start from " + ctx.from().name(),
                    ctx.vehicleCount() + " x " + ctx.vehicle().label() + " · " + req.travellers() + " travellers",
                    ctx.from().name());
            start.km = 0.0;

            LegResult onward = drive(ctx.onward(), startAbs);
            double arrival = onward.end();
            int arrivalDay = day(arrival);
            if (arrivalDay > days - 1) {
                return false;
            }
            add(arrival, arrival, EventType.ARRIVE, "Arrive in " + ctx.to().name(),
                    Math.round(ctx.onward().distanceKm()) + " km covered", ctx.to().name()).km = ctx.onward().distanceKm();

            if (ctx.back() == null) {
                int lastDay = days - 1;
                for (int d = arrivalDay; d < lastDay; d++) {
                    addNight(d, cityOf(ctx.to().code()));
                }
                checkInAtDestination(arrival, lastDay - arrivalDay);
                addDestinationBreakfasts(arrivalDay, lastDay, Double.NaN);
                scheduleDestination(arrival, Double.NaN, lastDay);
                if (!enoughTimeAtDestination()) {
                    return false;
                }
                addDestinationDinners(arrivalDay, lastDay);
                return true;
            }

            double returnStart = computeReturnStart(arrival);
            if (Double.isNaN(returnStart)) {
                return false;
            }
            int returnDay = day(returnStart);
            for (int d = arrivalDay; d < returnDay; d++) {
                addNight(d, cityOf(ctx.to().code()));
            }
            checkInAtDestination(arrival, returnDay - arrivalDay);
            addDestinationBreakfasts(arrivalDay, returnDay, returnStart);
            Map<Integer, Double> windowStarts = scheduleDestination(arrival, returnStart, returnDay);
            if (!enoughTimeAtDestination()) {
                return false;
            }
            if (returnDay > arrivalDay) {
                double checkout = windowStarts.containsKey(returnDay)
                        ? windowStarts.get(returnDay) - 10 : returnStart - 15;
                PlaceInfo hotel = lastDestinationHotel();
                add(checkout, checkout + 10, EventType.CHECK_OUT, "Check out" + (hotel != null ? " of " + hotel.name() : ""),
                        "Keep the luggage in the vehicle", ctx.to().name()).place = hotel;
            }

            onReturnLeg = true;
            add(returnStart, returnStart, EventType.START, "Start return journey to " + ctx.from().name(),
                    Math.round(ctx.back().distanceKm()) + " km to go", ctx.to().name());
            LegResult back = drive(ctx.back(), returnStart);
            if (day(back.end()) > days - 1) {
                return false;
            }
            add(back.end(), back.end(), EventType.RETURN_HOME, "Reach home in " + ctx.from().name(),
                    "Trip complete. Hope it was a great journey!", ctx.from().name()).km = ctx.back().distanceKm();
            addDestinationDinners(arrivalDay, returnDay - 1);
            return true;
        }

        /** Enough free time at the destination, and the must-see place (best match) fits in the plan. */
        private boolean enoughTimeAtDestination() {
            boolean somethingToDo = !ctx.attractions().isEmpty() || profile.type() == TourType.BUSINESS;
            if (somethingToDo && windowMinutes < MIN_SIGHTSEEING_MINUTES) {
                return false;
            }
            if (profile.type() == TourType.BUSINESS) {
                return true; // work is the purpose of the trip; sightseeing is a bonus
            }
            PlaceInfo mustSee = ctx.attractions().stream().filter(this::canEverFit).findFirst().orElse(null);
            return mustSee == null || visited.contains(mustSee);
        }

        /** True if the place's opening hours overlap our sightseeing hours long enough for a visit. */
        private boolean canEverFit(PlaceInfo p) {
            int visit = p.visitMinutes() == null ? 90 : p.visitMinutes();
            double from = profile.sightseeingStart();
            double to = profile.sightseeingEnd();
            if (p.openTime() != null && p.closeTime() != null && p.closeTime().isAfter(p.openTime())) {
                from = Math.max(from, minutes(p.openTime()));
                to = Math.min(to, minutes(p.closeTime()));
            }
            return to - from >= visit;
        }

        // ---------------- return timing ----------------

        private double computeReturnStart(double arrival) {
            int lastDay = days - 1;
            Build probe = new Build(ctx, days);
            probe.onReturnLeg = true;
            double probeStart = profile.dayStart();
            LegResult p1 = probe.drive(ctx.back(), probeStart);
            int spanDays = day(p1.end()) - day(probeStart) + 1;
            double candidate;
            if (spanDays == 1) {
                double latestArrival = lastDay * (double) DAY + profile.latestDriveEnd();
                double duration = p1.end() - p1.start();
                candidate = latestArrival - duration - 15;
                // Meals change with the start time, so probe once more at the candidate time of day.
                Build probe2 = new Build(ctx, days);
                probe2.onReturnLeg = true;
                double tod = candidate - lastDay * (double) DAY;
                if (tod > 0) {
                    LegResult p2 = probe2.drive(ctx.back(), tod);
                    if (day(p2.end()) == day(p2.start())) {
                        candidate = latestArrival - Math.max(duration, p2.end() - p2.start()) - 15;
                    } else {
                        candidate = lastDay * (double) DAY + profile.dayStart();
                    }
                }
                candidate = Math.min(candidate, lastDay * (double) DAY + profile.sightseeingEnd());
                candidate = Math.max(candidate, lastDay * (double) DAY + profile.dayStart());
                candidate = Math.floor(candidate / 15.0) * 15.0; // start on a quarter hour
            } else {
                candidate = (days - spanDays) * (double) DAY + profile.dayStart();
            }
            if (candidate < arrival + MIN_STAY_MINUTES) {
                return Double.NaN;
            }
            return candidate;
        }

        // ---------------- driving simulation ----------------

        LegResult drive(RouteInfo route, double startAbs) {
            VehicleSpec v = ctx.vehicle();
            double speed = v.avgSpeedKmph() / 60.0; // km per minute
            double total = route.distanceKm();
            List<RouteInfo.Waypoint> wps = route.waypoints();

            double km = 0;
            double t = startAbs;
            double lastFuelKm = 0;
            double driveToday = 0;
            double sinceBreak = 0;
            double dayStartKm = 0;
            double segKm = 0;
            double segT = t;
            int nextWp = 1;
            boolean overflow = false;
            List<Pass> passes = new ArrayList<>();

            while (total - km > 0.01) {
                int today = day(t);
                double tod = t - today * (double) DAY;
                double toDest = (total - km) / speed;
                double toWp = nextWp < wps.size() - 1 ? Math.max(0, (wps.get(nextWp).kmFromStart() - km) / speed) : INF;
                double fuelAt = lastFuelKm + v.refuelEveryKm();
                double toFuel = fuelAt < total - 40 ? Math.max(0, (fuelAt - km) / speed) : INF;
                double toBreak = Math.max(0, profile.breakEvery() - sinceBreak);
                if (toDest <= toBreak + 30) {
                    toBreak = INF; // almost there, no need for a break
                }
                Meal meal = nextMeal(today, tod);
                double toMeal = meal == null ? INF : Math.max(0, meal.preferred() - tod);
                if (toDest <= toMeal + 30) {
                    toMeal = INF; // eat at the destination instead
                }
                if (toMeal != INF && toMeal >= toBreak && toMeal - toBreak < 45) {
                    toBreak = INF; // the meal stop is the break
                }
                if (toFuel != INF && toFuel >= toBreak && toFuel - toBreak < 30) {
                    toBreak = INF; // the fuel stop is the break
                }
                double toLimit = overflow ? INF
                        : Math.max(0, Math.min(profile.maxDriveMinutes() - driveToday, profile.latestDriveEnd() - tod));

                double step = Math.min(Math.min(Math.min(toDest, toLimit), Math.min(toWp, toMeal)), Math.min(toFuel, toBreak));
                km += step * speed;
                t += step;
                driveToday += step;
                sinceBreak += step;

                if (step == toDest) {
                    km = total;
                    break;
                }
                if (step == toLimit) {
                    double progress = km - dayStartKm;
                    if (progress < 1) {
                        // Too late to start today (for example a late start time): begin tomorrow morning.
                        t = (today + 1) * (double) DAY + profile.dayStart();
                        segT = t;
                        driveToday = 0;
                        sinceBreak = 0;
                        continue;
                    }
                    Pass back = null;
                    for (Pass ps : passes) {
                        if (ps.km() - dayStartKm >= 0.6 * progress) {
                            back = ps; // a town we passed late in the day is a good place to stop
                        }
                    }
                    double aheadKm = nextWp < wps.size() - 1 ? wps.get(nextWp).kmFromStart() - km : total - km;
                    boolean homeAhead = onReturnLeg && nextWp >= wps.size() - 1;
                    if (aheadKm / speed <= (homeAhead ? 120 : 75)) {
                        overflow = true; // push on to the next town (or the destination) instead of a roadside halt
                        continue;
                    }
                    String haltCode;
                    String haltLabel;
                    if (back != null) {
                        truncateTo(back.eventIndex());
                        mealsDone.put(today, EnumSet.copyOf(withNone(back.mealsDone())));
                        km = back.km();
                        t = back.t();
                        lastFuelKm = back.lastFuelKm();
                        flushDrive(route, back.segKm(), back.segT(), km, t);
                        haltCode = wps.get(back.wpIndex()).code();
                        haltLabel = wps.get(back.wpIndex()).name();
                        nextWp = back.wpIndex() + 1;
                    } else {
                        flushDrive(route, segKm, segT, km, t);
                        RouteInfo.Waypoint near = nearest(route, km);
                        haltCode = near.code();
                        haltLabel = describe(route, km);
                    }
                    t = overnight(haltCode, haltLabel, t, km, back == null
                            && Math.abs(nearest(route, km).kmFromStart() - km) > NEAR_TOWN_KM);
                    segKm = km;
                    segT = t;
                    driveToday = 0;
                    sinceBreak = 0;
                    dayStartKm = km;
                    passes.clear();
                    overflow = false;
                    continue;
                }
                if (step == toWp) {
                    km = wps.get(nextWp).kmFromStart();
                    if (overflow) {
                        flushDrive(route, segKm, segT, km, t);
                        t = overnight(wps.get(nextWp).code(), wps.get(nextWp).name(), t, km, false);
                        segKm = km;
                        segT = t;
                        driveToday = 0;
                        sinceBreak = 0;
                        dayStartKm = km;
                        passes.clear();
                        overflow = false;
                    } else {
                        passes.add(new Pass(nextWp, km, t, events.size(), segKm, segT, lastFuelKm,
                                EnumSet.copyOf(withNone(mealsDone.getOrDefault(today, Set.of())))));
                    }
                    nextWp++;
                    continue;
                }
                if (step == toMeal) {
                    flushDrive(route, segKm, segT, km, t);
                    t = roadsideMeal(route, meal, km, t);
                    double fuelLeft = lastFuelKm + v.refuelEveryKm() - km;
                    if (fuelLeft < 80 && total - km > 60) {
                        t = fuelStop(route, km, t, false);
                        lastFuelKm = km;
                    }
                    sinceBreak = 0;
                    segKm = km;
                    segT = t;
                    continue;
                }
                if (step == toFuel) {
                    flushDrive(route, segKm, segT, km, t);
                    t = fuelStop(route, km, t, true);
                    lastFuelKm = km;
                    sinceBreak = 0;
                    segKm = km;
                    segT = t;
                    continue;
                }
                // tea / stretch break
                flushDrive(route, segKm, segT, km, t);
                t = teaBreak(route, km, t);
                sinceBreak = 0;
                segKm = km;
                segT = t;
            }
            flushDrive(route, segKm, segT, km, t);
            return new LegResult(startAbs, t);
        }

        private Set<Meal> withNone(Set<Meal> set) {
            return set.isEmpty() ? EnumSet.noneOf(Meal.class) : set;
        }

        private Meal nextMeal(int day, double tod) {
            Set<Meal> done = mealsDone.getOrDefault(day, Set.of());
            for (Meal m : Meal.values()) {
                if (req.meals().contains(m) && !done.contains(m) && tod <= m.windowEnd()) {
                    return m;
                }
            }
            return null;
        }

        private void markMeal(int day, Meal meal) {
            mealsDone.computeIfAbsent(day, d -> EnumSet.noneOf(Meal.class)).add(meal);
        }

        private void truncateTo(int index) {
            while (events.size() > index) {
                events.remove(events.size() - 1);
            }
        }

        private void flushDrive(RouteInfo route, double fromKm, double fromT, double toKm, double toT) {
            double km = toKm - fromKm;
            if (km < 0.5) {
                return;
            }
            double minutes = toT - fromT;
            Ev e = add(fromT, toT, EventType.DRIVE,
                    "Drive " + describe(route, fromKm) + " → " + describe(route, toKm),
                    Math.round(km) + " km · " + duration(minutes),
                    describe(route, toKm));
            e.km = round1(toKm);
            e.driveKm = km;
            e.driveMin = minutes;
            e.cost = Math.round(vehicleCostPerKm() * km);
        }

        private double roadsideMeal(RouteInfo route, Meal meal, double km, double t) {
            RouteInfo.Waypoint near = nearest(route, km);
            PlaceInfo eatery = Math.abs(near.kmFromStart() - km) <= NEAR_TOWN_KM
                    ? pickEatery(near.code())
                    : generic(near.code(), "EATERY", req.vegOnly() ? "Highway pure-veg restaurant" : "Highway family dhaba", 0);
            Ev e = add(t, t + meal.durationMinutes(), EventType.MEAL, meal.label() + " at " + eatery.name(),
                    eateryDetail(eatery), describe(route, km));
            e.km = round1(km);
            e.place = eatery;
            e.cost = mealCost(meal);
            e.costKey = "FOOD";
            markMeal(day(t), meal);
            return t + meal.durationMinutes();
        }

        private double fuelStop(RouteInfo route, double km, double t, boolean withBreak) {
            RouteInfo.Waypoint near = nearest(route, km);
            PlaceInfo fuel = Math.abs(near.kmFromStart() - km) <= NEAR_TOWN_KM
                    ? pick(near.code(), "FUEL", Tier.STANDARD, false).orElse(null) : null;
            if (fuel == null) {
                fuel = generic(near.code(), "FUEL", "Highway fuel station", 0);
            }
            int minutes = withBreak ? Math.max(15, profile.breakMinutes()) : 15;
            Ev e = add(t, t + minutes, EventType.FUEL, "Fuel stop: " + fuel.name(),
                    "Refuel " + ctx.vehicle().fuel().toLowerCase(Locale.ROOT)
                            + (withBreak ? ", restroom and tea break" : ", tyre air check"),
                    describe(route, km));
            e.km = round1(km);
            e.place = fuel;
            return t + minutes;
        }

        private double teaBreak(RouteInfo route, double km, double t) {
            String detail = switch (profile.type()) {
                case KIDS -> "Restroom, juice and leg-stretch break for the kids";
                case STUDENT -> "Head count, restroom and water break";
                case PILGRIM -> "Tea break and short rest";
                case BUSINESS -> "Quick coffee and calls";
                default -> "Tea, restroom and stretch break";
            };
            Ev e = add(t, t + profile.breakMinutes(), EventType.BREAK, "Tea & stretch break", detail, describe(route, km));
            e.km = round1(km);
            return t + profile.breakMinutes();
        }

        /** Stay the night in a city on the route; returns the time we start again next morning. */
        private double overnight(String cityCode, String label, double t, double km, boolean roadside) {
            int d = day(t);
            Night night = roadside ? addRoadsideNight(d, cityOf(cityCode), label) : addNight(d, cityOf(cityCode));
            Ev in = add(t, t + 20, EventType.CHECK_IN, "Night halt: check in at " + night.hotel().name(),
                    night.rooms() + (night.rooms() == 1 ? " room" : " rooms") + " · ₹" + night.pricePerRoom() + " per room",
                    label);
            in.km = round1(km);
            in.place = night.hotel();
            in.options = roadside ? List.of() : hotelOptions(cityCode);
            in.cost = (long) night.rooms() * night.pricePerRoom();
            in.costKey = "STAY";
            double after = t + 20;
            if (req.meals().contains(Meal.DINNER) && !mealsDone.getOrDefault(d, Set.of()).contains(Meal.DINNER)) {
                double dinnerAt = Math.max(after, d * (double) DAY + Meal.DINNER.windowStart());
                if (dinnerAt - d * (double) DAY <= Meal.DINNER.windowEnd()) {
                    PlaceInfo eatery = roadside ? night.hotel() : pickEatery(cityCode);
                    Ev dinner = add(dinnerAt, dinnerAt + Meal.DINNER.durationMinutes(), EventType.MEAL,
                            "Dinner at " + eatery.name(), eateryDetail(eatery), cityOf(cityCode).name());
                    dinner.place = eatery;
                    dinner.cost = mealCost(Meal.DINNER);
                    dinner.costKey = "FOOD";
                    markMeal(d, Meal.DINNER);
                }
            }
            double next = (d + 1) * (double) DAY + profile.dayStart();
            Ev out = add(next, next + 10, EventType.CHECK_OUT, "Check out and start the day",
                    "Early start keeps the group ahead of traffic", label);
            out.place = night.hotel();
            out.km = round1(km);
            return next + 10;
        }

        // ---------------- destination ----------------

        private void checkInAtDestination(double arrival, int nightsHere) {
            if (nightsHere <= 0) {
                return;
            }
            Night first = nights.stream().filter(n -> n.cityCode().equals(ctx.to().code())).findFirst().orElse(null);
            if (first == null) {
                return;
            }
            Ev e = add(arrival + 5, arrival + 35, EventType.CHECK_IN, "Check in at " + first.hotel().name(),
                    nightsHere + (nightsHere == 1 ? " night · " : " nights · ") + first.rooms()
                            + (first.rooms() == 1 ? " room" : " rooms") + " · ₹" + first.pricePerRoom() + " per room per night",
                    ctx.to().name());
            e.place = first.hotel();
            e.options = hotelOptions(ctx.to().code());
            e.cost = (long) first.rooms() * first.pricePerRoom() * nightsHere;
            e.costKey = "STAY";
        }

        private PlaceInfo lastDestinationHotel() {
            for (int i = nights.size() - 1; i >= 0; i--) {
                if (nights.get(i).cityCode().equals(ctx.to().code())) {
                    return nights.get(i).hotel();
                }
            }
            return null;
        }

        /** Fills free time at the destination. Returns the start of each day's sightseeing window. */
        private Map<Integer, Double> scheduleDestination(double arrival, double returnStart, int lastDay) {
            Map<Integer, Double> windowStarts = new HashMap<>();
            int arrivalDay = day(arrival);
            for (int d = arrivalDay; d <= lastDay; d++) {
                double base = d * (double) DAY;
                double ws = d == arrivalDay ? Math.max(arrival + 45, base + profile.sightseeingStart())
                        : base + profile.sightseeingStart();
                double we = base + profile.sightseeingEnd();
                if (!Double.isNaN(returnStart) && d == day(returnStart)) {
                    we = Math.min(we, returnStart - 30);
                }
                if (profile.type() == TourType.BUSINESS && ws <= base + 10 * 60 + 30 && we >= base + 17 * 60) {
                    windowStarts.put(d, ws);
                    double workEnd = businessDay(d, Math.max(ws, base + 9 * 60 + 30));
                    windowMinutes += workEnd - ws;
                    ws = workEnd;
                }
                if (we - ws >= 45) {
                    windowStarts.putIfAbsent(d, ws);
                    windowMinutes += we - ws;
                    fillWindow(d, ws, we);
                }
            }
            return windowStarts;
        }

        private double businessDay(int d, double from) {
            double base = d * (double) DAY;
            PlaceInfo hub = ctx.businessHubs().isEmpty() ? null : ctx.businessHubs().get(0);
            String where = hub != null ? hub.name() : ctx.to().name() + " business district";
            double lunchAt = base + 13 * 60;
            Ev work = add(from, lunchAt, EventType.BUSINESS, "Meetings & work at " + where,
                    "Client meetings, office visits or conference sessions", ctx.to().name());
            work.place = hub;
            double t = lunchAt;
            if (req.meals().contains(Meal.LUNCH) && !mealsDone.getOrDefault(d, Set.of()).contains(Meal.LUNCH)) {
                PlaceInfo eatery = pickEatery(ctx.to().code());
                Ev lunch = add(t, t + 45, EventType.MEAL, "Working lunch at " + eatery.name(), eateryDetail(eatery),
                        ctx.to().name());
                lunch.place = eatery;
                lunch.cost = mealCost(Meal.LUNCH);
                lunch.costKey = "FOOD";
                markMeal(d, Meal.LUNCH);
                t += 45;
            }
            double end = base + 17 * 60 + 30;
            Ev afternoon = add(t, end, EventType.BUSINESS, "Afternoon meetings at " + where,
                    "Wrap up the day's work", ctx.to().name());
            afternoon.place = hub;
            return end + 30;
        }

        private void fillWindow(int d, double ws, double we) {
            double base = d * (double) DAY;
            double t = ws;
            boolean first = true;
            boolean any = false;
            while (true) {
                Meal due = dueMeal(d, t - base, t - base + 30);
                if (due != null && t + due.durationMinutes() <= we + 30) {
                    t = destinationMeal(d, due, t);
                    continue;
                }
                PlaceInfo chosen = null;
                double chosenStart = 0;
                double chosenVisit = 0;
                // First try places that are open now (max 15 min wait), then allow waiting up to an hour,
                // and finally wait for a place that opens later (e.g. an evening aarti).
                for (int maxWait : new int[]{15, 60, DAY}) {
                    for (PlaceInfo p : ctx.attractions()) {
                        if (visited.contains(p)) {
                            continue;
                        }
                        double start = t + (first ? 0 : 30);
                        double visit = p.visitMinutes() == null ? 90 : p.visitMinutes();
                        if (p.openTime() != null && p.closeTime() != null && p.closeTime().isAfter(p.openTime())) {
                            double open = minutes(p.openTime());
                            double close = minutes(p.closeTime());
                            double tod = start - base;
                            if (tod < open) {
                                if (open - tod > maxWait) {
                                    continue;
                                }
                                start = base + open;
                            }
                            if (start - base + visit > close) {
                                continue;
                            }
                        }
                        if (start + visit > we) {
                            continue;
                        }
                        chosen = p;
                        chosenStart = start;
                        chosenVisit = visit;
                        break;
                    }
                    if (chosen != null) {
                        break;
                    }
                }
                if (chosen == null) {
                    break;
                }
                Meal during = dueMeal(d, t - base, chosenStart - base + chosenVisit / 2);
                if (during != null) {
                    t = destinationMeal(d, during, Math.max(t, base + during.windowStart()));
                    continue;
                }
                if (!first) {
                    Ev transfer = add(t, t + 30, EventType.DRIVE, "Local transfer to " + chosen.name(),
                            "Around 30 minutes in city traffic", ctx.to().name());
                    transfer.local = true;
                }
                double readyAt = t + (first ? 0 : 30);
                if (chosenStart - readyAt >= 60) {
                    add(readyAt, chosenStart, EventType.FREE_TIME, "Free time",
                            "Rest at the hotel, shop for souvenirs or try local food", ctx.to().name());
                }
                boolean temple = "TEMPLE".equals(chosen.kind());
                Ev visit = add(chosenStart, chosenStart + chosenVisit,
                        temple ? EventType.TEMPLE_VISIT : EventType.SIGHTSEEING, chosen.name(),
                        chosen.description(), ctx.to().name());
                visit.place = chosen;
                visit.cost = ticketCost(chosen);
                visit.costKey = "TICKETS";
                visited.add(chosen);
                t = chosenStart + chosenVisit;
                first = false;
                any = true;
            }
            // Meals that fall inside the window but after the last visit
            Meal late;
            while ((late = dueMeal(d, t - base, we - base)) != null && late != Meal.DINNER) {
                t = destinationMeal(d, late, Math.max(t, base + late.preferred()));
            }
            if (we - t >= 90) {
                add(t, we, EventType.FREE_TIME, "Free time",
                        "Shop for souvenirs, rest, or explore " + ctx.to().name() + " on your own", ctx.to().name());
            }
            if (any) {
                sightseeingDays.add(d);
            }
        }

        /** A selected, not-yet-eaten meal whose preferred time is before {@code untilTod} and window still open. */
        private Meal dueMeal(int d, double nowTod, double untilTod) {
            Set<Meal> done = mealsDone.getOrDefault(d, Set.of());
            for (Meal m : Meal.values()) {
                if (req.meals().contains(m) && !done.contains(m) && m.preferred() <= untilTod
                        && nowTod <= m.windowEnd() && nowTod + 30 >= m.windowStart()) {
                    return m;
                }
            }
            return null;
        }

        private double destinationMeal(int d, Meal meal, double t) {
            PlaceInfo eatery = pickEatery(ctx.to().code());
            Ev e = add(t, t + meal.durationMinutes(), EventType.MEAL, meal.label() + " at " + eatery.name(),
                    eateryDetail(eatery), ctx.to().name());
            e.place = eatery;
            e.cost = mealCost(meal);
            e.costKey = "FOOD";
            markMeal(d, meal);
            return t + meal.durationMinutes();
        }

        /** Breakfast at the hotel on mornings after a night at the destination (before sightseeing starts). */
        private void addDestinationBreakfasts(int arrivalDay, int lastDay, double returnStart) {
            if (!req.meals().contains(Meal.BREAKFAST)) {
                return;
            }
            PlaceInfo hotel = lastDestinationHotel();
            for (int d = arrivalDay + 1; d <= lastDay; d++) {
                if (mealsDone.getOrDefault(d, Set.of()).contains(Meal.BREAKFAST)) {
                    continue;
                }
                double base = d * (double) DAY;
                double firstActivity = base + profile.sightseeingStart();
                if (!Double.isNaN(returnStart) && day(returnStart) == d) {
                    firstActivity = Math.min(firstActivity, returnStart);
                }
                double at = Math.max(base + 7 * 60, firstActivity - 45);
                if (at + 30 > firstActivity || at - base > Meal.BREAKFAST.windowEnd()) {
                    continue; // the return drive will stop for breakfast on the highway
                }
                Ev e = add(at, at + 30, EventType.MEAL, "Breakfast at " + (hotel != null ? hotel.name() : "the hotel"),
                        "Fuel up for the day", ctx.to().name());
                e.place = hotel;
                e.cost = mealCost(Meal.BREAKFAST);
                e.costKey = "FOOD";
                markMeal(d, Meal.BREAKFAST);
            }
        }

        private void addDestinationDinners(int fromDay, int toDay) {
            if (!req.meals().contains(Meal.DINNER)) {
                return;
            }
            for (int d = fromDay; d <= toDay; d++) {
                if (mealsDone.getOrDefault(d, Set.of()).contains(Meal.DINNER)) {
                    continue;
                }
                double base = d * (double) DAY;
                double lastEnd = base;
                for (Ev e : events) {
                    if (day(e.start) == d) {
                        lastEnd = Math.max(lastEnd, e.end);
                    }
                }
                double at = Math.max(lastEnd + 15, base + Meal.DINNER.preferred() - 30);
                if (at - base > Meal.DINNER.windowEnd()) {
                    continue;
                }
                destinationMeal(d, Meal.DINNER, at);
            }
        }

        // ---------------- places helpers ----------------

        private Night addNight(int d, CityInfo city) {
            List<PlaceInfo> options = hotelOptions(city.code());
            PlaceInfo hotel = options.isEmpty()
                    ? generic(city.code(), "HOTEL", "Hotel in " + city.name() + " (book on arrival)", defaultRoomPrice())
                    : options.get(0);
            int rooms = (int) Math.ceil(req.travellers() / (double) profile.roomOccupancy());
            long price = hotel.priceMin() == null ? defaultRoomPrice() : hotel.priceMin();
            Night n = new Night(d, city.code(), city.name(), hotel, rooms, price);
            nights.add(n);
            return n;
        }

        private Night addRoadsideNight(int d, CityInfo nearestCity, String label) {
            int price = (int) Math.round(defaultRoomPrice() * 0.8);
            PlaceInfo hotel = generic(nearestCity.code(), "HOTEL", "Highway hotel " + label, price);
            int rooms = (int) Math.ceil(req.travellers() / (double) profile.roomOccupancy());
            Night n = new Night(d, nearestCity.code(), label, hotel, rooms, price);
            nights.add(n);
            return n;
        }

        private int defaultRoomPrice() {
            return switch (req.hotelTier()) {
                case BUDGET -> 1300;
                case STANDARD -> 3000;
                case PREMIUM -> 7000;
            };
        }

        private List<PlaceInfo> hotelOptions(String cityCode) {
            List<PlaceInfo> all = ctx.services().getOrDefault(cityCode + "|HOTEL", List.of());
            List<PlaceInfo> sorted = new ArrayList<>(all);
            sorted.sort(Comparator.comparing((PlaceInfo p) -> !req.hotelTier().name().equals(p.tier()))
                    .thenComparing(Comparator.comparingDouble(PlaceInfo::ratingOrDefault).reversed()));
            return sorted.stream().limit(3).toList();
        }

        private PlaceInfo pickEatery(String cityCode) {
            return pick(cityCode, "EATERY", req.hotelTier(), req.vegOnly())
                    .orElse(generic(cityCode, "EATERY",
                            (req.vegOnly() ? "Pure veg restaurant in " : "Family restaurant in ") + cityOf(cityCode).name(), 0));
        }

        /** Best match by tier, 24x7 and rating; places already used get a lower priority so meals vary. */
        private java.util.Optional<PlaceInfo> pick(String cityCode, String kind, Tier preferredTier, boolean vegOnly) {
            java.util.Optional<PlaceInfo> best = ctx.services().getOrDefault(cityCode + "|" + kind, List.of()).stream()
                    .filter(p -> !vegOnly || p.vegOnly())
                    .min(Comparator.comparing((PlaceInfo p) -> p.tier() != null && !preferredTier.name().equals(p.tier()))
                            .thenComparing(p -> !p.open24x7())
                            .thenComparingInt(p -> used.getOrDefault(p, 0))
                            .thenComparing(Comparator.comparingDouble(PlaceInfo::ratingOrDefault).reversed()));
            best.ifPresent(p -> used.merge(p, 1, Integer::sum));
            return best;
        }

        private PlaceInfo generic(String cityCode, String kind, String name, int price) {
            CityInfo c = cityOf(cityCode);
            return new PlaceInfo(null, c.code(), c.name(), kind, null, name, "Generic suggestion", List.of(), null,
                    price, price, req.hotelTier().name(), null, null, null, req.vegOnly(), "FUEL".equals(kind), null, true);
        }

        private CityInfo cityOf(String code) {
            if (ctx.to().code().equals(code)) {
                return ctx.to();
            }
            if (ctx.from().code().equals(code)) {
                return ctx.from();
            }
            for (RouteInfo r : new RouteInfo[]{ctx.onward(), ctx.back()}) {
                if (r == null) {
                    continue;
                }
                for (RouteInfo.Waypoint w : r.waypoints()) {
                    if (w.code().equals(code)) {
                        return new CityInfo(w.code(), w.name(), null, w.lat(), w.lon());
                    }
                }
            }
            return new CityInfo(code, code, null, 0, 0);
        }

        private String eateryDetail(PlaceInfo e) {
            StringBuilder sb = new StringBuilder(e.vegOnly() ? "Pure veg" : "Veg & non-veg");
            if (e.priceMin() != null && e.priceMin() > 0) {
                sb.append(" · approx ₹").append(e.priceMin()).append("-").append(e.priceMax()).append(" per person");
            }
            return sb.toString();
        }

        // ---------------- costs ----------------

        private long mealCost(Meal meal) {
            double perHead = rates.mealRate(req.hotelTier(), meal) * profile.foodMultiplier();
            return Math.round(perHead * (req.adults() + rates.childFactor() * req.children()));
        }

        private long ticketCost(PlaceInfo p) {
            if (p.priceMin() == null || p.priceMin() <= 0) {
                return 0;
            }
            // Children pay about half. On student tours we assume a 50% student concession for everyone.
            double adults = profile.type() == TourType.STUDENT ? req.adults() * 0.5 : req.adults();
            return Math.round(p.priceMin() * (adults + 0.5 * req.children()));
        }

        private double vehicleCostPerKm() {
            VehicleSpec v = ctx.vehicle();
            double perVehicle = req.ownVehicle()
                    ? rates.fuelPrice(v.fuel()) / v.mileageKmpl()
                    : v.rentalPerKm();
            return (perVehicle + v.tollPerKm()) * ctx.vehicleCount();
        }

        // ---------------- route helpers ----------------

        private RouteInfo.Waypoint nearest(RouteInfo route, double km) {
            RouteInfo.Waypoint best = route.waypoints().get(0);
            for (RouteInfo.Waypoint w : route.waypoints()) {
                if (Math.abs(w.kmFromStart() - km) < Math.abs(best.kmFromStart() - km)) {
                    best = w;
                }
            }
            return best;
        }

        private String describe(RouteInfo route, double km) {
            RouteInfo.Waypoint w = nearest(route, km);
            double diff = km - w.kmFromStart();
            if (Math.abs(diff) <= 12) {
                return w.name();
            }
            long d = Math.round(Math.abs(diff) / 5.0) * 5;
            return diff < 0 ? "~" + d + " km before " + w.name() : "~" + d + " km after " + w.name();
        }

        // ---------------- events ----------------

        private Ev add(double start, double end, EventType type, String title, String detail, String location) {
            Ev e = new Ev();
            e.start = start;
            e.end = end;
            e.type = type;
            e.title = title;
            e.detail = detail;
            e.location = location;
            e.returnLeg = onReturnLeg;
            events.add(e);
            return e;
        }

        // ---------------- final assembly ----------------

        TripPlan toPlan() {
            events.sort(Comparator.comparingDouble((Ev e) -> e.start).thenComparingInt(e -> e.type.ordinal()));
            Map<Integer, List<Ev>> byDay = new HashMap<>();
            for (Ev e : events) {
                byDay.computeIfAbsent(day(e.start), k -> new ArrayList<>()).add(e);
            }

            double travelKm = 0;
            double driveMinutes = 0;
            int stops = 0;
            Map<String, Long> costs = new HashMap<>();
            for (Ev e : events) {
                if (e.type == EventType.DRIVE && !e.local) {
                    travelKm += e.driveKm;
                    driveMinutes += e.driveMin;
                }
                if (e.type == EventType.SIGHTSEEING || e.type == EventType.TEMPLE_VISIT) {
                    stops++;
                }
                if (e.costKey != null) {
                    costs.merge(e.costKey, e.cost, Long::sum);
                }
            }

            List<TripPlan.DayPlan> dayPlans = new ArrayList<>();
            for (int d = 0; d < days; d++) {
                List<Ev> list = byDay.getOrDefault(d, List.of());
                double dayKm = 0;
                double dayDrive = 0;
                long dayCost = 0;
                int places = 0;
                List<TripPlan.Event> out = new ArrayList<>();
                for (Ev e : list) {
                    if (e.type == EventType.DRIVE && !e.local) {
                        dayKm += e.driveKm;
                        dayDrive += e.driveMin;
                    }
                    if (e.type == EventType.SIGHTSEEING || e.type == EventType.TEMPLE_VISIT) {
                        places++;
                    }
                    dayCost += e.cost;
                    out.add(new TripPlan.Event(clock(e.start), clock(e.end), e.type, e.title, e.detail, e.location,
                            e.km, e.cost > 0 ? e.cost : null, e.place, e.options));
                }
                final int dd = d;
                String overnight = nights.stream().filter(n -> n.day() == dd).map(Night::cityName).findFirst()
                        .orElse(list.stream().anyMatch(e -> e.type == EventType.RETURN_HOME) ? "Home" : null);
                dayPlans.add(new TripPlan.DayPlan(d + 1,
                        req.startDate() == null ? null : req.startDate().plusDays(d),
                        dayTitle(list), daySummary(dayKm, dayDrive, places, overnight),
                        round1(dayKm), (int) Math.round(dayDrive), overnight, dayCost, out));
            }

            List<TripPlan.Stay> stays = new ArrayList<>();
            int nightNo = 1;
            for (Night n : nights) {
                stays.add(new TripPlan.Stay(nightNo++, n.cityCode(), n.cityName(), n.hotel(), n.rooms(),
                        n.pricePerRoom(), (long) n.rooms() * n.pricePerRoom()));
            }

            TripPlan.Budget budget = budget(travelKm, costs);
            VehicleSpec v = ctx.vehicle();
            return new TripPlan(
                    req.tourType(), profile.label(), ctx.from(), ctx.to(), req.days(), days, req.startDate(),
                    new TripPlan.Vehicle(v.type(), v.label(), ctx.vehicleCount(), v.capacity(), req.ownVehicle(), v.fuel()),
                    new TripPlan.Travellers(req.adults(), req.children(), req.travellers()),
                    new TripPlan.Totals(round1(travelKm), (int) Math.round(driveMinutes), stops, nights.size()),
                    ctx.onward(), ctx.back(), dayPlans, stays, budget, tips(), warnings());
        }

        private String dayTitle(List<Ev> list) {
            boolean home = has(list, EventType.RETURN_HOME);
            boolean arrive = has(list, EventType.ARRIVE);
            boolean visit = has(list, EventType.SIGHTSEEING) || has(list, EventType.TEMPLE_VISIT);
            boolean work = has(list, EventType.BUSINESS);
            boolean drive = list.stream().anyMatch(e -> e.type == EventType.DRIVE && !e.local);
            boolean returning = list.stream().anyMatch(e -> e.type == EventType.DRIVE && !e.local && e.returnLeg);
            String to = ctx.to().name();
            if (home && visit) return "Last sights in " + to + " & journey home";
            if (home) return "Journey home to " + ctx.from().name();
            if (arrive && visit) return "Arrive in " + to + " & first sights";
            if (arrive && work) return "Arrive in " + to + " & get to work";
            if (arrive) return "Journey to " + to;
            if (returning) return "On the road home";
            if (drive) return "On the road to " + to;
            if (work) return "Business day in " + to;
            if (visit) return "Explore " + to;
            return "Free day in " + to;
        }

        private String daySummary(double km, double driveMin, int places, String overnight) {
            List<String> parts = new ArrayList<>();
            if (km >= 1) {
                parts.add(Math.round(km) + " km · " + duration(driveMin) + " driving");
            }
            if (places > 0) {
                parts.add(places + (places == 1 ? " place" : " places") + " to visit");
            }
            if (overnight != null) {
                parts.add("Home".equals(overnight) ? "back home" : "night in " + overnight);
            }
            return String.join(" · ", parts);
        }

        private boolean has(List<Ev> list, EventType type) {
            return list.stream().anyMatch(e -> e.type == type);
        }

        private TripPlan.Budget budget(double travelKm, Map<String, Long> costs) {
            VehicleSpec v = ctx.vehicle();
            int n = ctx.vehicleCount();
            double localKm = sightseeingDays.size() * (double) rates.localKmPerSightseeingDay();
            double totalKm = travelKm + localKm;
            List<TripPlan.BudgetLine> lines = new ArrayList<>();

            long vehicleCost;
            String vehicleNote;
            if (req.ownVehicle()) {
                double litres = totalKm / v.mileageKmpl() * n;
                double price = rates.fuelPrice(v.fuel());
                vehicleCost = Math.round(litres * price);
                vehicleNote = String.format(Locale.ROOT, "%.0f km (incl. %.0f km local) · %.0f L %s at ₹%.0f/L%s",
                        totalKm, localKm, litres, v.fuel().toLowerCase(Locale.ROOT), price,
                        n > 1 ? " · " + n + " vehicles" : "");
            } else {
                double billable = Math.max(totalKm, rates.minRentalKmPerDay() * (double) days);
                vehicleCost = Math.round(billable * v.rentalPerKm() * n + (long) v.driverBataPerDay() * days * n);
                vehicleNote = String.format(Locale.ROOT, "%.0f billable km x ₹%.0f/km (min %d km/day) + driver bata ₹%d/day%s",
                        billable, v.rentalPerKm(), rates.minRentalKmPerDay(), v.driverBataPerDay(),
                        n > 1 ? " · " + n + " vehicles" : "");
            }
            lines.add(new TripPlan.BudgetLine("VEHICLE", req.ownVehicle() ? "Fuel" : "Vehicle hire", vehicleCost, vehicleNote));

            long tolls = Math.round(travelKm * v.tollPerKm() * n);
            lines.add(new TripPlan.BudgetLine("TOLLS", "Tolls (approx)", tolls,
                    String.format(Locale.ROOT, "%.0f highway km", travelKm)));

            long food = costs.getOrDefault("FOOD", 0L);
            lines.add(new TripPlan.BudgetLine("FOOD", "Food", food, req.meals().isEmpty()
                    ? "No meals selected" : req.meals().size() + " meal types · " + req.hotelTier().name().toLowerCase(Locale.ROOT) + " restaurants"));

            long stay = costs.getOrDefault("STAY", 0L);
            int roomsPerNight = (int) Math.ceil(req.travellers() / (double) profile.roomOccupancy());
            lines.add(new TripPlan.BudgetLine("STAY", "Hotels", stay, nights.isEmpty() ? "Day trip, no overnight stay"
                    : nights.size() + (nights.size() == 1 ? " night · " : " nights · ") + roomsPerNight
                    + (roomsPerNight == 1 ? " room per night" : " rooms per night")));

            long tickets = costs.getOrDefault("TICKETS", 0L);
            lines.add(new TripPlan.BudgetLine("TICKETS", "Entry tickets", tickets,
                    profile.type() == TourType.STUDENT ? "Student concession assumed" : "Approximate entry fees"));

            long subtotal = vehicleCost + tolls + food + stay + tickets;
            long buffer = Math.round(subtotal * rates.bufferPercent() / 100.0);
            lines.add(new TripPlan.BudgetLine("BUFFER", "Buffer (parking, tips, misc)", buffer,
                    (int) rates.bufferPercent() + "% safety margin"));

            long total = subtotal + buffer;
            long perPerson = Math.round(total / (double) req.travellers());
            return new TripPlan.Budget(lines, total, perPerson, "INR");
        }

        private List<String> tips() {
            List<String> tips = new ArrayList<>();
            switch (profile.type()) {
                case STUDENT -> {
                    tips.add("Carry school ID cards: many museums and monuments give student concessions.");
                    tips.add("Keep one teacher for every 10 students and do a head count at every stop.");
                    tips.add("Share the day's plan with parents in a WhatsApp group.");
                }
                case KIDS -> {
                    tips.add("Driving is limited to about 7 hours a day with a break every 2 hours.");
                    tips.add("Carry snacks, water, a first-aid kit and a change of clothes.");
                }
                case FAMILY -> tips.add("Book family rooms in advance during holidays and long weekends.");
                case PILGRIM -> {
                    tips.add("Book darshan / special-entry tickets online in advance where available.");
                    tips.add("Temples follow dress codes; carry traditional wear.");
                }
                case TOURIST -> tips.add("Start sightseeing early to beat the heat and the crowds.");
                case BUSINESS -> tips.add("Keep a buffer before meetings: city traffic can add 30-60 minutes.");
            }
            boolean viaForest = routeHas("SSM");
            if (viaForest) {
                tips.add("The Srisailam ghat road runs through the Nallamala forest; check the night closure timings of the forest check-posts and cross in daylight.");
            }
            if (!req.ownVehicle()) {
                tips.add("Rental rates usually include fuel; tolls, parking and state permits are often extra.");
            }
            tips.add("Fuel prices, tolls, hotel tariffs and timings are estimates. Please verify before you travel.");
            return tips;
        }

        private boolean routeHas(String code) {
            for (RouteInfo r : new RouteInfo[]{ctx.onward(), ctx.back()}) {
                if (r != null && r.waypoints().stream().anyMatch(w -> w.code().equals(code))) {
                    return true;
                }
            }
            return false;
        }

        private List<String> warnings() {
            List<String> w = new ArrayList<>(ctx.warnings());
            if (days > req.days()) {
                w.add(0, req.days() + (req.days() == 1 ? " day is" : " days are") + " not enough for this trip with a "
                        + ctx.vehicle().label().toLowerCase(Locale.ROOT) + ": safe driving limits for a "
                        + profile.label().toLowerCase(Locale.ROOT) + " plus time to see " + ctx.to().name()
                        + " need " + days + " days, so this plan uses " + days + " days.");
            }
            if (ctx.vehicleCount() > 1) {
                w.add(ctx.vehicleCount() + " vehicles are needed for " + req.travellers() + " travellers.");
            }
            return w;
        }
    }

    // ------------------------------------------------------------------------------------------------
    // small helpers
    // ------------------------------------------------------------------------------------------------

    static int day(double abs) {
        return (int) Math.floor(abs / DAY);
    }

    static double minutes(LocalTime t) {
        return t.getHour() * 60 + t.getMinute();
    }

    static LocalTime clock(double abs) {
        long m = Math.round(abs / 5.0) * 5;
        m = ((m % DAY) + DAY) % DAY;
        return LocalTime.of((int) (m / 60), (int) (m % 60));
    }

    static double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }

    static String duration(double minutes) {
        long m = Math.round(minutes);
        long h = m / 60;
        long r = m % 60;
        if (h == 0) return r + " min";
        if (r == 0) return h + "h";
        return h + "h " + r + "m";
    }

    // Exposed for unit tests
    static Map<EventType, Integer> countByType(TripPlan plan) {
        Map<EventType, Integer> counts = new EnumMap<>(EventType.class);
        plan.dayPlans().forEach(d -> d.events().forEach(e -> counts.merge(e.type(), 1, Integer::sum)));
        return counts;
    }
}
