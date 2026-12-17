package com.yatramitra.places.place;

import com.yatramitra.places.common.NotFoundException;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PlaceService {

    private static final Sort BEST_FIRST = Sort.by(Sort.Order.desc("rating"), Sort.Order.asc("name"));

    private final PlaceRepository places;

    public PlaceService(PlaceRepository places) {
        this.places = places;
    }

    public List<PlaceDto> search(Collection<String> cityCodes, Collection<PlaceKind> kinds, String tourType,
                                 String tier, Boolean vegOnly) {
        List<String> codes = cityCodes == null ? List.of()
                : cityCodes.stream().map(String::toUpperCase).toList();
        Specification<Place> spec = Specification.allOf(
                PlaceSpecs.inCities(codes),
                PlaceSpecs.ofKinds(kinds),
                PlaceSpecs.suitableFor(tourType),
                PlaceSpecs.ofTier(tier),
                PlaceSpecs.vegOnly(vegOnly));
        return places.findAll(spec, BEST_FIRST).stream().map(PlaceDto::from).toList();
    }

    public PlaceDto byId(long id) {
        return places.findById(id).map(PlaceDto::from)
                .orElseThrow(() -> new NotFoundException("Place not found: " + id));
    }
}
