package com.agrifresh.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CropProfileControllerIT extends AbstractApiIntegrationTest {

    @Test
    @DisplayName("Any authenticated user can list the seeded crop profiles")
    void authenticatedUserCanListCropProfiles() throws Exception {
        AuthedUser user = registerFarmer("9876550001", "Profile Viewer");

        mockMvc.perform(get("/api/crop-profiles")
                        .header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(6)));
    }

    @Test
    @DisplayName("Any authenticated user can fetch a crop profile by its crop key")
    void authenticatedUserCanFetchCropProfileByKey() throws Exception {
        AuthedUser user = registerFarmer("9876550002", "Profile Viewer 2");

        mockMvc.perform(get("/api/crop-profiles/by-key/{cropKey}", "TOMATO")
                        .header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cropKey", is("TOMATO")))
                .andExpect(jsonPath("$.displayName", is("Tomato")));
    }

    @Test
    @DisplayName("Fetching an unknown crop key returns 404")
    void fetchingUnknownCropKeyReturns404() throws Exception {
        AuthedUser user = registerFarmer("9876550003", "Profile Viewer 3");

        mockMvc.perform(get("/api/crop-profiles/by-key/{cropKey}", "DRAGONFRUIT")
                        .header("Authorization", bearer(user)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Fetching a crop profile by unknown id returns 404")
    void fetchingUnknownCropProfileIdReturns404() throws Exception {
        AuthedUser user = registerFarmer("9876550004", "Profile Viewer 4");

        mockMvc.perform(get("/api/crop-profiles/{id}", UUID.randomUUID())
                        .header("Authorization", bearer(user)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Crop profile endpoints require authentication")
    void cropProfileEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/crop-profiles"))
                .andExpect(status().isUnauthorized());
    }
}
