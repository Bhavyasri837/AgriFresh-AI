package com.agrifresh.controller;

import com.agrifresh.dto.FarmRequest;
import com.agrifresh.dto.FarmResponse;
import com.agrifresh.security.CustomUserDetails;
import com.agrifresh.service.FarmService;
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
 * Farm CRUD. Every endpoint is scoped to the authenticated caller's own farms
 * (or, for ADMIN, any farm) - see {@link com.agrifresh.security.OwnershipGuard}.
 */
@RestController
@RequestMapping("/api/farms")
public class FarmController {

    private final FarmService farmService;

    public FarmController(FarmService farmService) {
        this.farmService = farmService;
    }

    @PostMapping
    public ResponseEntity<FarmResponse> createFarm(@AuthenticationPrincipal CustomUserDetails principal,
                                                    @Valid @RequestBody FarmRequest request) {
        FarmResponse response = farmService.createFarm(principal, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<FarmResponse>> listMyFarms(@AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(farmService.listMyFarms(principal));
    }

    @GetMapping("/{farmId}")
    public ResponseEntity<FarmResponse> getFarm(@AuthenticationPrincipal CustomUserDetails principal,
                                                 @PathVariable UUID farmId) {
        return ResponseEntity.ok(farmService.getFarm(principal, farmId));
    }

    @PutMapping("/{farmId}")
    public ResponseEntity<FarmResponse> updateFarm(@AuthenticationPrincipal CustomUserDetails principal,
                                                    @PathVariable UUID farmId,
                                                    @Valid @RequestBody FarmRequest request) {
        return ResponseEntity.ok(farmService.updateFarm(principal, farmId, request));
    }

    @DeleteMapping("/{farmId}")
    public ResponseEntity<Void> deleteFarm(@AuthenticationPrincipal CustomUserDetails principal,
                                            @PathVariable UUID farmId) {
        farmService.deleteFarm(principal, farmId);
        return ResponseEntity.noContent().build();
    }
}
