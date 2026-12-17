package com.yatramitra.places.place;

import java.util.Collection;
import org.springframework.data.jpa.domain.Specification;

/** Small, composable filters used by the search endpoint. Each returns null when the filter is not used. */
final class PlaceSpecs {

    private PlaceSpecs() {
    }

    static Specification<Place> inCities(Collection<String> cityCodes) {
        if (cityCodes == null || cityCodes.isEmpty()) {
            return null;
        }
        return (root, query, cb) -> root.get("city").get("code").in(cityCodes);
    }

    static Specification<Place> ofKinds(Collection<PlaceKind> kinds) {
        if (kinds == null || kinds.isEmpty()) {
            return null;
        }
        return (root, query, cb) -> root.get("kind").in(kinds);
    }

    static Specification<Place> suitableFor(String tourType) {
        if (tourType == null || tourType.isBlank()) {
            return null;
        }
        String pattern = "%" + tourType.toUpperCase() + "%";
        // Hotels, eateries and fuel stations have no suitable_for value: they suit everyone.
        return (root, query, cb) -> cb.or(
                cb.isNull(root.get("suitableFor")),
                cb.like(root.get("suitableFor"), pattern));
    }

    static Specification<Place> ofTier(String tier) {
        if (tier == null || tier.isBlank()) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("tier"), tier.toUpperCase());
    }

    static Specification<Place> vegOnly(Boolean vegOnly) {
        if (vegOnly == null || !vegOnly) {
            return null;
        }
        return (root, query, cb) -> cb.isTrue(root.get("vegOnly"));
    }
}
