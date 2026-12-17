package com.yatramitra.planner.web;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** API contract tests that do not need places-service or route-service to be running. */
@SpringBootTest
@AutoConfigureMockMvc
class TripApiTest {

    @Autowired
    MockMvc mvc;

    @Test
    void optionsListsAllTourTypes() throws Exception {
        mvc.perform(get("/api/trips/options"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tourTypes", hasSize(6)))
                .andExpect(jsonPath("$.vehicles", hasSize(5)));
    }

    @Test
    void missingDestinationGivesFriendlyError() throws Exception {
        mvc.perform(post("/api/trips/plan").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tourType":"FAMILY","fromCity":"HYD","toCity":"","days":2,"adults":2}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", is("Choose your destination")));
    }

    @Test
    void unknownTourTypeGives400() throws Exception {
        mvc.perform(post("/api/trips/plan").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tourType":"SPACE","fromCity":"HYD","toCity":"TIR","days":2,"adults":2}
                                """))
                .andExpect(status().isBadRequest());
    }
}
