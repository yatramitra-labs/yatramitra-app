package com.yatramitra.route;

import static org.hamcrest.Matchers.closeTo;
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
class RouteApiTest {

    @Autowired
    MockMvc mvc;

    @Test
    void mumbaiToHyderabadGoesViaPuneAndSolapur() throws Exception {
        mvc.perform(get("/api/routes").param("from", "MUM").param("to", "HYD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source", is("GRAPH")))
                .andExpect(jsonPath("$.distanceKm", closeTo(705.0, 0.1)))
                .andExpect(jsonPath("$.waypoints[1].code", is("PNQ")))
                .andExpect(jsonPath("$.waypoints[2].code", is("SOL")));
    }

    @Test
    void unknownCityGives404() throws Exception {
        mvc.perform(get("/api/routes").param("from", "MUM").param("to", "XXX"))
                .andExpect(status().isNotFound());
    }

    @Test
    void sameCityGives400() throws Exception {
        mvc.perform(get("/api/routes").param("from", "HYD").param("to", "HYD"))
                .andExpect(status().isBadRequest());
    }
}
