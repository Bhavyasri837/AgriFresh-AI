package com.agrifresh.controller;

import com.agrifresh.dto.CropBatchRequest;
import com.agrifresh.dto.EnvironmentalReadingRequest;
import com.agrifresh.dto.FarmRequest;
import com.agrifresh.entity.enums.QuantityUnit;
import com.agrifresh.entity.enums.ReadingSource;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EnvironmentalReadingControllerIT extends AbstractApiIntegrationTest {

    @Autowired
    private CropProfileRepository cropProfileRepository;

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

    private UUID createBatch(AuthedUser owner, UUID farmId) throws Exception {
        CropBatchRequest request = CropBatchRequest.builder()
                .farmId(farmId)
                .cropProfileId(cropProfileRepository.findByCropKey("TOMATO").orElseThrow().getId())
                .quantity(new BigDecimal("100"))
                .unit(QuantityUnit.KG)
                .harvestDate(LocalDate.now().minusDays(1))
                .build();
        MvcResult result = mockMvc.perform(post("/api/crop-batches")
                        .header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();
        Map<?, ?> body = objectMapper.readValue(result.getResponse().getContentAsString(), Map.class);
        return UUID.fromString((String) body.get("id"));
    }

    @Test
    @DisplayName("Farmer can add, list, fetch, and delete an environmental reading on their own batch")
    void farmerCanManageOwnEnvironmentalReadings() throws Exception {
        AuthedUser farmer = registerFarmer("9876540001", "Reading Farmer");
        UUID farmId = createFarm(farmer, "Reading Farm");
        UUID batchId = createBatch(farmer, farmId);

        EnvironmentalReadingRequest request = EnvironmentalReadingRequest.builder()
                .cropBatchId(batchId)
                .temperatureC(new BigDecimal("18.5"))
                .humidityPct(new BigDecimal("88.0"))
                .source(ReadingSource.MANUAL)
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/environmental-readings")
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.cropBatchId", is(batchId.toString())))
                .andExpect(jsonPath("$.source", is("MANUAL")))
                .andExpect(jsonPath("$.recordedAt", notNullValue()))
                .andReturn();

        Map<?, ?> created = objectMapper.readValue(createResult.getResponse().getContentAsString(), Map.class);
        UUID readingId = UUID.fromString((String) created.get("id"));

        mockMvc.perform(get("/api/environmental-readings/batch/{batchId}", batchId)
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/environmental-readings/{id}", readingId)
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/environmental-readings/{id}", readingId)
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/environmental-readings/{id}", readingId)
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Farmer B cannot add, read, or delete environmental readings on Farmer A's batch")
    void farmerCannotAccessAnotherFarmersReadings() throws Exception {
        AuthedUser farmerA = registerFarmer("9876540002", "Farmer A4");
        AuthedUser farmerB = registerFarmer("9876540003", "Farmer B4");

        UUID farmAId = createFarm(farmerA, "Farmer A4's Farm");
        UUID batchAId = createBatch(farmerA, farmAId);

        EnvironmentalReadingRequest hostileCreate = EnvironmentalReadingRequest.builder()
                .cropBatchId(batchAId)
                .temperatureC(new BigDecimal("35.0"))
                .source(ReadingSource.MANUAL)
                .build();

        mockMvc.perform(post("/api/environmental-readings")
                        .header("Authorization", bearer(farmerB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(hostileCreate)))
                .andExpect(status().isForbidden());

        EnvironmentalReadingRequest legitCreate = EnvironmentalReadingRequest.builder()
                .cropBatchId(batchAId)
                .temperatureC(new BigDecimal("19.0"))
                .humidityPct(new BigDecimal("90.0"))
                .source(ReadingSource.MANUAL)
                .build();
        MvcResult createResult = mockMvc.perform(post("/api/environmental-readings")
                        .header("Authorization", bearer(farmerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(legitCreate)))
                .andExpect(status().isCreated())
                .andReturn();
        Map<?, ?> created = objectMapper.readValue(createResult.getResponse().getContentAsString(), Map.class);
        UUID readingId = UUID.fromString((String) created.get("id"));

        mockMvc.perform(get("/api/environmental-readings/{id}", readingId)
                        .header("Authorization", bearer(farmerB)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/environmental-readings/batch/{batchId}", batchAId)
                        .header("Authorization", bearer(farmerB)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/environmental-readings/{id}", readingId)
                        .header("Authorization", bearer(farmerB)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Submitting a reading with humidity above 100% returns 400")
    void submittingOutOfRangeHumidityReturns400() throws Exception {
        AuthedUser farmer = registerFarmer("9876540004", "Range Farmer");
        UUID farmId = createFarm(farmer, "Range Farm");
        UUID batchId = createBatch(farmer, farmId);

        EnvironmentalReadingRequest invalid = EnvironmentalReadingRequest.builder()
                .cropBatchId(batchId)
                .humidityPct(new BigDecimal("150.0"))
                .source(ReadingSource.MANUAL)
                .build();

        mockMvc.perform(post("/api/environmental-readings")
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }
}
