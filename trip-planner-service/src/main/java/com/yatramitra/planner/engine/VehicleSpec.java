package com.yatramitra.planner.engine;

/**
 * Vehicle assumptions (Indian highways, average including slow stretches).
 *
 * @param avgSpeedKmph  realistic average highway speed
 * @param refuelEveryKm plan a fuel stop after this many km
 * @param rentalPerKm   typical hire rate in INR per km, fuel included
 * @param tollPerKm     rough toll estimate in INR per km
 */
public record VehicleSpec(
        VehicleType type,
        String label,
        int capacity,
        double avgSpeedKmph,
        double mileageKmpl,
        String fuel,
        int refuelEveryKm,
        double rentalPerKm,
        double tollPerKm,
        int driverBataPerDay) {

    public static VehicleSpec of(VehicleType type) {
        return switch (type) {
            case CAR -> new VehicleSpec(type, "Car (hatchback / sedan)", 4, 65, 15, "PETROL", 330, 12, 1.6, 400);
            case SUV -> new VehicleSpec(type, "SUV / MUV (Innova, Ertiga)", 7, 62, 12, "DIESEL", 360, 16, 1.6, 400);
            case TEMPO_TRAVELLER -> new VehicleSpec(type, "Tempo Traveller (12 seats)", 12, 55, 10, "DIESEL", 380, 24, 2.6, 500);
            case MINI_BUS -> new VehicleSpec(type, "Mini bus (26 seats)", 26, 50, 7, "DIESEL", 330, 32, 5.0, 600);
            case SCHOOL_BUS -> new VehicleSpec(type, "School / tourist bus (40 seats)", 40, 45, 5, "DIESEL", 280, 45, 5.0, 700);
        };
    }
}
