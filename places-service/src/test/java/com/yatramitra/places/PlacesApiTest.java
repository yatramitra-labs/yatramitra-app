package com.yatramitra.places;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class PlacesApiTest {

    @Autowired
    MockMvc mvc;

    @Test
    void listsCitiesWithDestinationsFirst() throws Exception {
        mvc.perform(get("/api/places/cities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThan(40)))
                .andExpect(jsonPath("$[0].destination", is(true)));
    }

    @Test
    void returnsTemplesForPilgrims() throws Exception {
        mvc.perform(get("/api/places").param("cities", "TIR").param("kinds", "TEMPLE").param("tourType", "PILGRIM"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThan(2)))
                .andExpect(jsonPath("$[*].kind", everyItem(is("TEMPLE"))));
    }

    @Test
    void filtersHotelsByTier() throws Exception {
        mvc.perform(get("/api/places").param("cities", "SOL").param("kinds", "HOTEL").param("tier", "BUDGET"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].tier", everyItem(is("BUDGET"))));
    }

    @Test
    void unknownCityGives404() throws Exception {
        mvc.perform(get("/api/places/cities/XYZ")).andExpect(status().isNotFound());
    }
}
