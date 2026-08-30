package com.agrifresh.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Metadata for a photo attached to a crop batch. This API only records where the
 * image lives (path/URL) and when it was captured; actual file upload/storage is a
 * Phase 9 concern (the `storage` package) and computer-vision analysis is Phase 9 too.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchImageRequest {

    @NotNull(message = "Crop batch is required")
    private UUID cropBatchId;

    @NotBlank(message = "Image path is required")
    @Size(max = 500, message = "Image path must not exceed 500 characters")
    private String imagePath;

    @PastOrPresent(message = "Captured-at cannot be in the future")
    private Instant capturedAt;
}
