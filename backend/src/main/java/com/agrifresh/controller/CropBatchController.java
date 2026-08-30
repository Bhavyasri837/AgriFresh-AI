package com.agrifresh.controller;

import com.agrifresh.dto.CropBatchRequest;
import com.agrifresh.dto.CropBatchResponse;
import com.agrifresh.security.CustomUserDetails;
import com.agrifresh.service.CropBatchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Crop batch CRUD. Every endpoint is scoped to batches belonging to farms the
 * authenticated caller owns (or, for ADMIN, any batch) - see
 * {@link com.agrifresh.security.OwnershipGuard}.
 */
@RestController
@RequestMapping("/api/crop-batches")
public class CropBatchController {

    private final CropBatchService cropBatchService;

    public CropBatchController(CropBatchService cropBatchService) {
        this.cropBatchService = cropBatchService;
    }

    @PostMapping
    public ResponseEntity<CropBatchResponse> createCropBatch(@AuthenticationPrincipal CustomUserDetails principal,
                                                              @Valid @RequestBody CropBatchRequest request) {
        CropBatchResponse response = cropBatchService.createCropBatch(principal, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<CropBatchResponse>> listMyCropBatches(@AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(cropBatchService.listMyCropBatches(principal));
    }

    @GetMapping("/farm/{farmId}")
    public ResponseEntity<List<CropBatchResponse>> listCropBatchesForFarm(@AuthenticationPrincipal CustomUserDetails principal,
                                                                          @PathVariable UUID farmId) {
        return ResponseEntity.ok(cropBatchService.listCropBatchesForFarm(principal, farmId));
    }

    @GetMapping("/{cropBatchId}")
    public ResponseEntity<CropBatchResponse> getCropBatch(@AuthenticationPrincipal CustomUserDetails principal,
                                                           @PathVariable UUID cropBatchId) {
        return ResponseEntity.ok(cropBatchService.getCropBatch(principal, cropBatchId));
    }

    @PutMapping("/{cropBatchId}")
    public ResponseEntity<CropBatchResponse> updateCropBatch(@AuthenticationPrincipal CustomUserDetails principal,
                                                              @PathVariable UUID cropBatchId,
                                                              @Valid @RequestBody CropBatchRequest request) {
        return ResponseEntity.ok(cropBatchService.updateCropBatch(principal, cropBatchId, request));
    }

    @DeleteMapping("/{cropBatchId}")
    public ResponseEntity<Void> deleteCropBatch(@AuthenticationPrincipal CustomUserDetails principal,
                                                 @PathVariable UUID cropBatchId) {
        cropBatchService.deleteCropBatch(principal, cropBatchId);
        return ResponseEntity.noContent().build();
    }
}
