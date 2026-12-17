package com.yatramitra.planner.engine;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** The complete answer sent to the UI. */
public record TripPlan(
        TourType tourType,
        String tourLabel,
        CityInfo from,
        CityInfo to,
        int requestedDays,
        int days,
        LocalDate startDate,
        Vehicle vehicle,
        Travellers travellers,
        Totals totals,
        RouteInfo route,
        RouteInfo returnRoute,
        List<DayPlan> dayPlans,
        List<Stay> stays,
        Budget budget,
        List<String> tips,
        List<String> warnings) {

    public record Vehicle(VehicleType type, String label, int count, int capacity, boolean ownVehicle, String fuel) {
    }

    public record Travellers(int adults, int children, int total) {
    }

    public record Totals(double distanceKm, int driveMinutes, int sightseeingStops, int nights) {
    }

    public record DayPlan(
            int day,
            LocalDate date,
            String title,
            String summary,
            double distanceKm,
            int driveMinutes,
            String overnightCity,
            long estimatedCost,
            List<Event> events) {
    }

    public record Event(
            LocalTime time,
            LocalTime endTime,
            EventType type,
            String title,
            String detail,
            String location,
            Double kmMark,
            Long cost,
            PlaceInfo place,
            List<PlaceInfo> options) {
    }

    public record Stay(int night, String cityCode, String cityName, PlaceInfo hotel, int rooms, long pricePerRoom, long total) {
    }

    public record Budget(List<BudgetLine> lines, long total, long perPerson, String currency) {
    }

    public record BudgetLine(String key, String label, long amount, String note) {
    }
}
