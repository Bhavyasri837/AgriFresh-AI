package com.agrifresh.controller;

import com.agrifresh.dto.CropProfileResponse;
import com.agrifresh.service.CropProfileService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Read-only crop profile reference data (seeded via Flyway). Any authenticated user may
 * view these - they are shared configuration, not owned by an individual farmer.
 */
@RestController
@RequestMapping("/api/crop-profiles")
public class CropProfileController {

    private final CropProfileService cropProfileService;

    public CropProfileController(CropProfileService cropProfileService) {
        this.cropProfileService = cropProfileService;
    }

    @GetMapping
    public ResponseEntity<List<CropProfileResponse>> listActiveCropProfiles() {
        return ResponseEntity.ok(cropProfileService.listActiveCropProfiles());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CropProfileResponse> getCropProfile(@PathVariable UUID id) {
        return ResponseEntity.ok(cropProfileService.getCropProfile(id));
    }

    @GetMapping("/by-key/{cropKey}")
    public ResponseEntity<CropProfileResponse> getCropProfileByKey(@PathVariable String cropKey) {
        return ResponseEntity.ok(cropProfileService.getCropProfileByKey(cropKey));
    }
}
