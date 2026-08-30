package com.agrifresh.controller;

import com.agrifresh.dto.FarmRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class FarmControllerIT extends AbstractApiIntegrationTest {

    @Test
    @DisplayName("Farmer can create, list, fetch, update, and delete their own farm")
    void farmerCanManageOwnFarm() throws Exception {
        AuthedUser farmer = registerFarmer("9876510001", "Owner Farmer");

        FarmRequest createRequest = FarmRequest.builder()
                .name("Green Valley Farm")
                .village("Kondapur")
                .district("Rangareddy")
                .state("Telangana")
                .pincode("500084")
                .latitude(new BigDecimal("17.454300"))
                .longitude(new BigDecimal("78.371800"))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/farms")
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.ownerId", is(farmer.userId().toString())))
                .andExpect(jsonPath("$.name", is("Green Valley Farm")))
                .andReturn();

        Map<?, ?> created = objectMapper.readValue(createResult.getResponse().getContentAsString(), Map.class);
        UUID farmId = UUID.fromString((String) created.get("id"));

        mockMvc.perform(get("/api/farms")
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is(farmId.toString())));

        mockMvc.perform(get("/api/farms/{id}", farmId)
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Green Valley Farm")));

        FarmRequest updateRequest = FarmRequest.builder()
                .name("Green Valley Farm - Renamed")
                .village("Kondapur")
                .district("Rangareddy")
                .state("Telangana")
                .build();

        mockMvc.perform(put("/api/farms/{id}", farmId)
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Green Valley Farm - Renamed")));

        mockMvc.perform(delete("/api/farms/{id}", farmId)
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/farms/{id}", farmId)
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Farmer B cannot read, update, or delete Farmer A's farm by guessing the UUID")
    void farmerCannotAccessAnotherFarmersFarm() throws Exception {
        AuthedUser farmerA = registerFarmer("9876510002", "Farmer A");
        AuthedUser farmerB = registerFarmer("9876510003", "Farmer B");

        FarmRequest createRequest = FarmRequest.builder().name("Farmer A's Private Farm").build();

        MvcResult createResult = mockMvc.perform(post("/api/farms")
                        .header("Authorization", bearer(farmerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        Map<?, ?> created = objectMapper.readValue(createResult.getResponse().getContentAsString(), Map.class);
        UUID farmAId = UUID.fromString((String) created.get("id"));

        // Farmer B tries to read Farmer A's farm by UUID.
        mockMvc.perform(get("/api/farms/{id}", farmAId)
                        .header("Authorization", bearer(farmerB)))
                .andExpect(status().isForbidden());

        // Farmer B tries to update Farmer A's farm.
        FarmRequest hostileUpdate = FarmRequest.builder().name("Hijacked").build();
        mockMvc.perform(put("/api/farms/{id}", farmAId)
                        .header("Authorization", bearer(farmerB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(hostileUpdate)))
                .andExpect(status().isForbidden());

        // Farmer B tries to delete Farmer A's farm.
        mockMvc.perform(delete("/api/farms/{id}", farmAId)
                        .header("Authorization", bearer(farmerB)))
                .andExpect(status().isForbidden());

        // Farmer A's farm is completely untouched.
        mockMvc.perform(get("/api/farms/{id}", farmAId)
                        .header("Authorization", bearer(farmerA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Farmer A's Private Farm")));

        // Farmer B's own farm list is empty - they cannot see Farmer A's farm there either.
        mockMvc.perform(get("/api/farms")
                        .header("Authorization", bearer(farmerB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("Creating a farm without a name returns 400 Bad Request")
    void creatingFarmWithoutNameReturns400() throws Exception {
        AuthedUser farmer = registerFarmer("9876510004", "No Name Farmer");

        FarmRequest invalidRequest = FarmRequest.builder().village("SomeVillage").build();

        mockMvc.perform(post("/api/farms")
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));
    }

    @Test
    @DisplayName("Fetching a non-existent farm returns 404 Not Found")
    void fetchingUnknownFarmReturns404() throws Exception {
        AuthedUser farmer = registerFarmer("9876510005", "Lookup Farmer");

        mockMvc.perform(get("/api/farms/{id}", UUID.randomUUID())
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Farm endpoints require authentication")
    void farmEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/farms"))
                .andExpect(status().isUnauthorized());
    }
}
