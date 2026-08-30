package com.agrifresh.controller;

import com.agrifresh.dto.CropBatchRequest;
import com.agrifresh.dto.FarmRequest;
import com.agrifresh.entity.CropProfile;
import com.agrifresh.entity.enums.BatchStatus;
import com.agrifresh.entity.enums.MaturityStage;
import com.agrifresh.entity.enums.QuantityUnit;
import com.agrifresh.repository.CropProfileRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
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

class CropBatchControllerIT extends AbstractApiIntegrationTest {

    @Autowired
    private CropProfileRepository cropProfileRepository;

    private UUID tomatoProfileId() {
        return cropProfileRepository.findByCropKey("TOMATO").orElseThrow().getId();
    }

    private UUID createFarm(AuthedUser owner, String name) throws Exception {
        FarmRequest request = FarmRequest.builder().name(name).build();
        MvcResult result = mockMvc.perform(post("/api/farms")
                        .header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();
        Map<?, ?> body = objectMapper.readValue(result.getResponse().getContentAsString(), Map.class);
        return UUID.fromString((String) body.get("id"));
    }

    private CropBatchRequest.CropBatchRequestBuilder validBatchRequestBuilder(UUID farmId) {
        return CropBatchRequest.builder()
                .farmId(farmId)
                .cropProfileId(tomatoProfileId())
                .variety("Roma")
                .quantity(new BigDecimal("250.5"))
                .unit(QuantityUnit.CRATE)
                .harvestDate(LocalDate.now().minusDays(1))
                .maturityStage(MaturityStage.RIPE);
    }

    @Test
    @DisplayName("Farmer can create, list, fetch, update, and delete a crop batch on their own farm")
    void farmerCanManageOwnCropBatch() throws Exception {
        AuthedUser farmer = registerFarmer("9876520001", "Batch Farmer");
        UUID farmId = createFarm(farmer, "Batch Test Farm");

        CropBatchRequest createRequest = validBatchRequestBuilder(farmId).build();

        MvcResult createResult = mockMvc.perform(post("/api/crop-batches")
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.batchCode", notNullValue()))
                .andExpect(jsonPath("$.farmId", is(farmId.toString())))
                .andExpect(jsonPath("$.cropKey", is("TOMATO")))
                .andExpect(jsonPath("$.status", is("ACTIVE")))
                .andReturn();

        Map<?, ?> created = objectMapper.readValue(createResult.getResponse().getContentAsString(), Map.class);
        UUID batchId = UUID.fromString((String) created.get("id"));

        mockMvc.perform(get("/api/crop-batches")
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/crop-batches/farm/{farmId}", farmId)
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/crop-batches/{id}", batchId)
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.variety", is("Roma")));

        CropBatchRequest updateRequest = validBatchRequestBuilder(farmId)
                .variety("San Marzano")
                .status(BatchStatus.MONITORING)
                .build();

        mockMvc.perform(put("/api/crop-batches/{id}", batchId)
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.variety", is("San Marzano")))
                .andExpect(jsonPath("$.status", is("MONITORING")));

        mockMvc.perform(delete("/api/crop-batches/{id}", batchId)
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/crop-batches/{id}", batchId)
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Farmer B cannot create a batch on Farmer A's farm, nor read/update/delete Farmer A's batch")
    void farmerCannotAccessAnotherFarmersCropBatch() throws Exception {
        AuthedUser farmerA = registerFarmer("9876520002", "Farmer A");
        AuthedUser farmerB = registerFarmer("9876520003", "Farmer B");

        UUID farmAId = createFarm(farmerA, "Farmer A's Farm");

        // Farmer B tries to create a batch directly on Farmer A's farm.
        CropBatchRequest hostileCreate = validBatchRequestBuilder(farmAId).build();
        mockMvc.perform(post("/api/crop-batches")
                        .header("Authorization", bearer(farmerB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(hostileCreate)))
                .andExpect(status().isForbidden());

        // Farmer A creates a legitimate batch on their own farm.
        MvcResult createResult = mockMvc.perform(post("/api/crop-batches")
                        .header("Authorization", bearer(farmerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validBatchRequestBuilder(farmAId).build())))
                .andExpect(status().isCreated())
                .andReturn();
        Map<?, ?> created = objectMapper.readValue(createResult.getResponse().getContentAsString(), Map.class);
        UUID batchAId = UUID.fromString((String) created.get("id"));

        // Farmer B tries to read Farmer A's batch by UUID.
        mockMvc.perform(get("/api/crop-batches/{id}", batchAId)
                        .header("Authorization", bearer(farmerB)))
                .andExpect(status().isForbidden());

        // Farmer B tries to list batches for Farmer A's farm.
        mockMvc.perform(get("/api/crop-batches/farm/{farmId}", farmAId)
                        .header("Authorization", bearer(farmerB)))
                .andExpect(status().isForbidden());

        // Farmer B tries to update Farmer A's batch.
        mockMvc.perform(put("/api/crop-batches/{id}", batchAId)
                        .header("Authorization", bearer(farmerB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validBatchRequestBuilder(farmAId).variety("Stolen").build())))
                .andExpect(status().isForbidden());

        // Farmer B tries to delete Farmer A's batch.
        mockMvc.perform(delete("/api/crop-batches/{id}", batchAId)
                        .header("Authorization", bearer(farmerB)))
                .andExpect(status().isForbidden());

        // Farmer B's own batch list is empty.
        mockMvc.perform(get("/api/crop-batches")
                        .header("Authorization", bearer(farmerB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("Farmer cannot re-assign their own batch onto a farm they don't own")
    void farmerCannotReassignBatchToAnotherFarmersFarm() throws Exception {
        AuthedUser farmerA = registerFarmer("9876520004", "Farmer A2");
        AuthedUser farmerB = registerFarmer("9876520005", "Farmer B2");

        UUID farmAId = createFarm(farmerA, "Farmer A2's Farm");
        UUID farmBId = createFarm(farmerB, "Farmer B2's Farm");

        MvcResult createResult = mockMvc.perform(post("/api/crop-batches")
                        .header("Authorization", bearer(farmerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validBatchRequestBuilder(farmAId).build())))
                .andExpect(status().isCreated())
                .andReturn();
        Map<?, ?> created = objectMapper.readValue(createResult.getResponse().getContentAsString(), Map.class);
        UUID batchId = UUID.fromString((String) created.get("id"));

        // Farmer A tries to move their own batch onto Farmer B's farm - must be rejected,
        // since Farmer A does not own the destination farm.
        CropBatchRequest hostileReassign = validBatchRequestBuilder(farmBId).build();
        mockMvc.perform(put("/api/crop-batches/{id}", batchId)
                        .header("Authorization", bearer(farmerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(hostileReassign)))
                .andExpect(status().isForbidden());

        // The batch is still on Farmer A's original farm.
        mockMvc.perform(get("/api/crop-batches/{id}", batchId)
                        .header("Authorization", bearer(farmerA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.farmId", is(farmAId.toString())));
    }

    @Test
    @DisplayName("Creating a batch with invalid data (missing farm, non-positive quantity) returns 400")
    void creatingBatchWithInvalidDataReturns400() throws Exception {
        AuthedUser farmer = registerFarmer("9876520006", "Invalid Data Farmer");

        CropBatchRequest missingFarm = validBatchRequestBuilder(null).build();
        mockMvc.perform(post("/api/crop-batches")
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(missingFarm)))
                .andExpect(status().isBadRequest());

        UUID farmId = createFarm(farmer, "Validation Farm");
        CropBatchRequest zeroQuantity = validBatchRequestBuilder(farmId).quantity(BigDecimal.ZERO).build();
        mockMvc.perform(post("/api/crop-batches")
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(zeroQuantity)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Creating a batch on a non-existent farm returns 404")
    void creatingBatchOnUnknownFarmReturns404() throws Exception {
        AuthedUser farmer = registerFarmer("9876520007", "Ghost Farm Farmer");

        CropBatchRequest request = validBatchRequestBuilder(UUID.randomUUID()).build();
        mockMvc.perform(post("/api/crop-batches")
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }
}
