package com.yatramitra.places.place;

import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

public record PlaceDto(
        Long id,
        String cityCode,
        String cityName,
        PlaceKind kind,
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

    public static PlaceDto from(Place p) {
        List<String> suitable = p.getSuitableFor() == null
                ? List.of()
                : Arrays.stream(p.getSuitableFor().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        return new PlaceDto(
                p.getId(),
                p.getCity().getCode(),
                p.getCity().getName(),
                p.getKind(),
                p.getCategory(),
                p.getName(),
                p.getDescription(),
                suitable,
                p.getRating() == null ? null : p.getRating().doubleValue(),
                p.getPriceMin(),
                p.getPriceMax(),
                p.getTier(),
                p.getVisitMinutes(),
                p.getOpenTime(),
                p.getCloseTime(),
                p.isVegOnly(),
                p.isOpen24x7(),
                p.getAmenities(),
                p.isSampleData());
    }
}
