package com.yatramitra.places.city;

public record CityDto(
        String code,
        String name,
        String state,
        double latitude,
        double longitude,
        String description,
        boolean destination) {

    public static CityDto from(City c) {
        return new CityDto(c.getCode(), c.getName(), c.getState(), c.getLatitude(), c.getLongitude(),
                c.getDescription(), c.isDestination());
    }
}
