package com.agrifresh.controller;

import com.agrifresh.dto.EnvironmentalReadingRequest;
import com.agrifresh.dto.EnvironmentalReadingResponse;
import com.agrifresh.security.CustomUserDetails;
import com.agrifresh.service.EnvironmentalReadingService;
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
 * Environmental (temperature/humidity) readings for a crop batch - manually entered or,
 * in future phases, pulled from a weather API. Every endpoint is scoped to readings on
 * batches belonging to farms the authenticated caller owns (or, for ADMIN, any reading).
 */
@RestController
@RequestMapping("/api/environmental-readings")
public class EnvironmentalReadingController {

    private final EnvironmentalReadingService environmentalReadingService;

    public EnvironmentalReadingController(EnvironmentalReadingService environmentalReadingService) {
        this.environmentalReadingService = environmentalReadingService;
    }

    @PostMapping
    public ResponseEntity<EnvironmentalReadingResponse> addReading(@AuthenticationPrincipal CustomUserDetails principal,
                                                                    @Valid @RequestBody EnvironmentalReadingRequest request) {
        EnvironmentalReadingResponse response = environmentalReadingService.addReading(principal, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/batch/{cropBatchId}")
    public ResponseEntity<List<EnvironmentalReadingResponse>> listReadingsForBatch(@AuthenticationPrincipal CustomUserDetails principal,
                                                                                   @PathVariable UUID cropBatchId) {
        return ResponseEntity.ok(environmentalReadingService.listReadingsForBatch(principal, cropBatchId));
    }

    @GetMapping("/{readingId}")
    public ResponseEntity<EnvironmentalReadingResponse> getReading(@AuthenticationPrincipal CustomUserDetails principal,
                                                                    @PathVariable UUID readingId) {
        return ResponseEntity.ok(environmentalReadingService.getReading(principal, readingId));
    }

    @DeleteMapping("/{readingId}")
    public ResponseEntity<Void> deleteReading(@AuthenticationPrincipal CustomUserDetails principal,
                                               @PathVariable UUID readingId) {
        environmentalReadingService.deleteReading(principal, readingId);
        return ResponseEntity.noContent().build();
    }
}
