package com.agrifresh.controller;

import com.agrifresh.dto.BatchImageRequest;
import com.agrifresh.dto.CropBatchRequest;
import com.agrifresh.dto.FarmRequest;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BatchImageControllerIT extends AbstractApiIntegrationTest {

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
    @DisplayName("Farmer can add, list, fetch, and delete an image on their own batch")
    void farmerCanManageOwnBatchImages() throws Exception {
        AuthedUser farmer = registerFarmer("9876530001", "Image Farmer");
        UUID farmId = createFarm(farmer, "Image Farm");
        UUID batchId = createBatch(farmer, farmId);

        BatchImageRequest request = BatchImageRequest.builder()
                .cropBatchId(batchId)
                .imagePath("/uploads/batches/sample-tomato-1.jpg")
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/batch-images")
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.cropBatchId", is(batchId.toString())))
                .andExpect(jsonPath("$.imagePath", is("/uploads/batches/sample-tomato-1.jpg")))
                .andExpect(jsonPath("$.uploadedById", is(farmer.userId().toString())))
                .andReturn();

        Map<?, ?> created = objectMapper.readValue(createResult.getResponse().getContentAsString(), Map.class);
        UUID imageId = UUID.fromString((String) created.get("id"));

        mockMvc.perform(get("/api/batch-images/batch/{batchId}", batchId)
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/batch-images/{id}", imageId)
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/batch-images/{id}", imageId)
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/batch-images/{id}", imageId)
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Farmer B cannot add, read, or delete images on Farmer A's batch")
    void farmerCannotAccessAnotherFarmersBatchImages() throws Exception {
        AuthedUser farmerA = registerFarmer("9876530002", "Farmer A3");
        AuthedUser farmerB = registerFarmer("9876530003", "Farmer B3");

        UUID farmAId = createFarm(farmerA, "Farmer A3's Farm");
        UUID batchAId = createBatch(farmerA, farmAId);

        BatchImageRequest hostileCreate = BatchImageRequest.builder()
                .cropBatchId(batchAId)
                .imagePath("/uploads/batches/hostile.jpg")
                .build();

        mockMvc.perform(post("/api/batch-images")
                        .header("Authorization", bearer(farmerB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(hostileCreate)))
                .andExpect(status().isForbidden());

        BatchImageRequest legitCreate = BatchImageRequest.builder()
                .cropBatchId(batchAId)
                .imagePath("/uploads/batches/legit.jpg")
                .build();
        MvcResult createResult = mockMvc.perform(post("/api/batch-images")
                        .header("Authorization", bearer(farmerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(legitCreate)))
                .andExpect(status().isCreated())
                .andReturn();
        Map<?, ?> created = objectMapper.readValue(createResult.getResponse().getContentAsString(), Map.class);
        UUID imageId = UUID.fromString((String) created.get("id"));

        mockMvc.perform(get("/api/batch-images/{id}", imageId)
                        .header("Authorization", bearer(farmerB)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/batch-images/batch/{batchId}", batchAId)
                        .header("Authorization", bearer(farmerB)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/batch-images/{id}", imageId)
                        .header("Authorization", bearer(farmerB)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Adding an image with a blank path returns 400")
    void addingImageWithBlankPathReturns400() throws Exception {
        AuthedUser farmer = registerFarmer("9876530004", "Blank Path Farmer");
        UUID farmId = createFarm(farmer, "Blank Path Farm");
        UUID batchId = createBatch(farmer, farmId);

        BatchImageRequest invalid = BatchImageRequest.builder()
                .cropBatchId(batchId)
                .imagePath("")
                .build();

        mockMvc.perform(post("/api/batch-images")
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }
}
