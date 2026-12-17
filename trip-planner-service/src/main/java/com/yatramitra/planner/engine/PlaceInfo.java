package com.yatramitra.planner.engine;

import java.time.LocalTime;
import java.util.List;

/** A place returned by places-service (sightseeing, temple, hotel, eatery or fuel station). */
public record PlaceInfo(
        Long id,
        String cityCode,
        String cityName,
        String kind,
        String category,
        String name,
        String description,
        List<String> suitableFor,
        Double rating,
        Integer priceMin,
        Integer priceMax,
        String tier,
        Integer visitMinutes,
        LocalTime openTime,
        LocalTime closeTime,
        boolean vegOnly,
        boolean open24x7,
        String amenities,
        boolean sampleData) {

    public double ratingOrDefault() {
        return rating == null ? 4.0 : rating;
    }

    public boolean suits(TourType type) {
        return suitableFor == null || suitableFor.isEmpty() || suitableFor.contains(type.name());
    }
}
