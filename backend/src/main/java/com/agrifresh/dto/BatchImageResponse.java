package com.agrifresh.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchImageResponse {

    private UUID id;
    private UUID cropBatchId;
    private String imagePath;
    private UUID uploadedById;
    private String uploadedByName;
    private Instant capturedAt;
    private Instant createdAt;
}
