package com.agrifresh.controller;

import com.agrifresh.dto.BatchImageRequest;
import com.agrifresh.dto.BatchImageResponse;
import com.agrifresh.security.CustomUserDetails;
import com.agrifresh.service.BatchImageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Batch image METADATA only (path/URL + capture time) - see {@link com.agrifresh.entity.BatchImage}.
 * Actual file upload/storage is a Phase 9 concern. Every endpoint is scoped to images
 * belonging to batches on farms the authenticated caller owns (or, for ADMIN, any image).
 */
@RestController
@RequestMapping("/api/batch-images")
public class BatchImageController {

    private final BatchImageService batchImageService;

    public BatchImageController(BatchImageService batchImageService) {
        this.batchImageService = batchImageService;
    }

    @PostMapping
    public ResponseEntity<BatchImageResponse> addImage(@AuthenticationPrincipal CustomUserDetails principal,
                                                        @Valid @RequestBody BatchImageRequest request) {
        BatchImageResponse response = batchImageService.addImage(principal, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/batch/{cropBatchId}")
    public ResponseEntity<List<BatchImageResponse>> listImagesForBatch(@AuthenticationPrincipal CustomUserDetails principal,
                                                                       @PathVariable UUID cropBatchId) {
        return ResponseEntity.ok(batchImageService.listImagesForBatch(principal, cropBatchId));
    }

    @GetMapping("/{imageId}")
    public ResponseEntity<BatchImageResponse> getImage(@AuthenticationPrincipal CustomUserDetails principal,
                                                        @PathVariable UUID imageId) {
        return ResponseEntity.ok(batchImageService.getImage(principal, imageId));
    }

    @DeleteMapping("/{imageId}")
    public ResponseEntity<Void> deleteImage(@AuthenticationPrincipal CustomUserDetails principal,
                                             @PathVariable UUID imageId) {
        batchImageService.deleteImage(principal, imageId);
        return ResponseEntity.noContent().build();
    }
}
