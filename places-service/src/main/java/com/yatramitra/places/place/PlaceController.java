package com.yatramitra.places.place;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/places")
public class PlaceController {

    private final PlaceService service;

    public PlaceController(PlaceService service) {
        this.service = service;
    }

    /**
     * Example: GET /api/places?cities=HYD,SOL&kinds=EATERY,FUEL&tier=BUDGET
     */
    @GetMapping
    @Operation(summary = "Search places by cities, kinds, tour type, tier and veg-only")
    public List<PlaceDto> search(
            @Parameter(description = "City codes, e.g. HYD,PNQ") @RequestParam(required = false) List<String> cities,
            @Parameter(description = "SIGHTSEEING, TEMPLE, HOTEL, EATERY, FUEL") @RequestParam(required = false) List<PlaceKind> kinds,
            @Parameter(description = "STUDENT, KIDS, FAMILY, PILGRIM, TOURIST, BUSINESS") @RequestParam(required = false) String tourType,
            @Parameter(description = "BUDGET, STANDARD, PREMIUM") @RequestParam(required = false) String tier,
            @RequestParam(required = false) Boolean vegOnly) {
        return service.search(cities, kinds, tourType, tier, vegOnly);
    }

    @GetMapping("/{id:\\d+}")
    @Operation(summary = "One place by id")
    public PlaceDto one(@PathVariable long id) {
        return service.byId(id);
    }
}
