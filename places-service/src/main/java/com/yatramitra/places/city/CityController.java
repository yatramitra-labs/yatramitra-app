package com.yatramitra.places.city;

import com.yatramitra.places.common.NotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/places/cities")
public class CityController {

    private final CityRepository cities;

    public CityController(CityRepository cities) {
        this.cities = cities;
    }

    @GetMapping
    @Operation(summary = "All cities. Popular destinations come first.")
    public List<CityDto> all() {
        return cities.findAllByOrderByDestinationDescNameAsc().stream().map(CityDto::from).toList();
    }

    @GetMapping("/{code}")
    @Operation(summary = "One city by its code, e.g. HYD")
    public CityDto one(@PathVariable String code) {
        return cities.findById(code.toUpperCase())
                .map(CityDto::from)
                .orElseThrow(() -> new NotFoundException("City not found: " + code));
    }
}
