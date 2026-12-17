package com.yatramitra.planner.engine;

import java.util.List;

/**
 * Travel rules for each kind of tour. All times are minutes of the day.
 *
 * @param maxDriveMinutes  max driving per day (safety rule: students and kids drive less)
 * @param latestDriveEnd   no driving after this time
 * @param dayStart         when the group starts on travel days after the first
 * @param breakEvery       tea/stretch break after this much continuous driving
 * @param preferredCategories most preferred first
 * @param roomOccupancy    people per hotel room
 */
public record TourProfile(
        TourType type,
        String label,
        int maxDriveMinutes,
        int latestDriveEnd,
        int dayStart,
        int breakEvery,
        int breakMinutes,
        int sightseeingStart,
        int sightseeingEnd,
        List<String> preferredCategories,
        double foodMultiplier,
        int roomOccupancy,
        boolean forceVeg) {

    private static int at(int h, int m) {
        return h * 60 + m;
    }

    public static TourProfile of(TourType type) {
        return switch (type) {
            case STUDENT -> new TourProfile(type, "Student science tour", 540, at(20, 30), at(6, 0), 150, 15,
                    at(9, 0), at(18, 30), List.of("SCIENCE", "MUSEUM", "HERITAGE", "NATURE"), 0.85, 4, false);
            case KIDS -> new TourProfile(type, "Kids tour", 420, at(19, 30), at(7, 0), 120, 20,
                    at(9, 30), at(18, 0), List.of("KIDS", "SCIENCE", "NATURE", "MUSEUM"), 0.9, 3, false);
            case FAMILY -> new TourProfile(type, "Family tour", 600, at(21, 0), at(6, 0), 150, 15,
                    at(9, 0), at(19, 0), List.of("HERITAGE", "NATURE", "KIDS", "SPIRITUAL", "MUSEUM", "SHOPPING"), 1.0, 3, false);
            case PILGRIM -> new TourProfile(type, "Pilgrimage", 600, at(21, 0), at(5, 0), 180, 15,
                    at(6, 0), at(20, 0), List.of("SPIRITUAL"), 0.8, 3, true);
            case TOURIST -> new TourProfile(type, "Sightseeing tour", 600, at(21, 30), at(6, 0), 180, 15,
                    at(8, 30), at(19, 30), List.of("HERITAGE", "NATURE", "MUSEUM", "SHOPPING", "SPIRITUAL"), 1.0, 2, false);
            case BUSINESS -> new TourProfile(type, "Business trip", 720, at(22, 30), at(5, 30), 210, 10,
                    at(9, 30), at(20, 30), List.of("BUSINESS", "HERITAGE", "NATURE"), 1.3, 1, false);
        };
    }
}
