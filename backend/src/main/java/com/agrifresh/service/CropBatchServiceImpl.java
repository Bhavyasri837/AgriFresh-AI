package com.agrifresh.service;

import com.agrifresh.dto.CropBatchRequest;
import com.agrifresh.dto.CropBatchResponse;
import com.agrifresh.entity.CropBatch;
import com.agrifresh.entity.CropProfile;
import com.agrifresh.entity.Farm;
import com.agrifresh.entity.User;
import com.agrifresh.entity.enums.BatchStatus;
import com.agrifresh.exception.DuplicateResourceException;
import com.agrifresh.exception.ResourceNotFoundException;
import com.agrifresh.repository.CropBatchRepository;
import com.agrifresh.repository.CropProfileRepository;
import com.agrifresh.repository.FarmRepository;
import com.agrifresh.repository.UserRepository;
import com.agrifresh.security.CustomUserDetails;
import com.agrifresh.security.OwnershipGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CropBatchServiceImpl implements CropBatchService {

    private static final int MAX_BATCH_CODE_GENERATION_ATTEMPTS = 5;

    private final CropBatchRepository cropBatchRepository;
    private final FarmRepository farmRepository;
    private final CropProfileRepository cropProfileRepository;
    private final UserRepository userRepository;

    public CropBatchServiceImpl(CropBatchRepository cropBatchRepository,
                                 FarmRepository farmRepository,
                                 CropProfileRepository cropProfileRepository,
                                 UserRepository userRepository) {
        this.cropBatchRepository = cropBatchRepository;
        this.farmRepository = farmRepository;
        this.cropProfileRepository = cropProfileRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public CropBatchResponse createCropBatch(CustomUserDetails principal, CropBatchRequest request) {
        Farm farm = findFarmOrThrow(request.getFarmId());
        OwnershipGuard.checkOwnerOrAdmin(farm.getOwner().getId(), principal);

        CropProfile cropProfile = findCropProfileOrThrow(request.getCropProfileId());

        User createdBy = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        CropBatch batch = new CropBatch();
        batch.setFarm(farm);
        batch.setCropProfile(cropProfile);
        batch.setCreatedBy(createdBy);
        batch.setBatchCode(resolveBatchCode(request.getBatchCode(), cropProfile));
        applyRequest(batch, request, /* isCreate */ true);

        CropBatch saved = cropBatchRepository.save(batch);
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CropBatchResponse> listMyCropBatches(CustomUserDetails principal) {
        return cropBatchRepository.findByFarm_Owner_Id(principal.getId()).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CropBatchResponse> listCropBatchesForFarm(CustomUserDetails principal, UUID farmId) {
        Farm farm = findFarmOrThrow(farmId);
        OwnershipGuard.checkOwnerOrAdmin(farm.getOwner().getId(), principal);

        return cropBatchRepository.findByFarmId(farmId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public CropBatchResponse getCropBatch(CustomUserDetails principal, UUID cropBatchId) {
        CropBatch batch = findBatchOrThrow(cropBatchId);
        OwnershipGuard.checkOwnerOrAdmin(batch.getFarm().getOwner().getId(), principal);
        return toResponse(batch);
    }

    @Override
    @Transactional
    public CropBatchResponse updateCropBatch(CustomUserDetails principal, UUID cropBatchId, CropBatchRequest request) {
        CropBatch batch = findBatchOrThrow(cropBatchId);
        OwnershipGuard.checkOwnerOrAdmin(batch.getFarm().getOwner().getId(), principal);

        // Allow re-assigning the batch to a different farm only if the caller also
        // owns that destination farm - otherwise a farmer could move their own batch
        // into another farmer's farm (or vice versa) purely by editing the request body.
        if (request.getFarmId() != null && !request.getFarmId().equals(batch.getFarm().getId())) {
            Farm newFarm = findFarmOrThrow(request.getFarmId());
            OwnershipGuard.checkOwnerOrAdmin(newFarm.getOwner().getId(), principal);
            batch.setFarm(newFarm);
        }

        if (request.getCropProfileId() != null && !request.getCropProfileId().equals(batch.getCropProfile().getId())) {
            batch.setCropProfile(findCropProfileOrThrow(request.getCropProfileId()));
        }

        if (StringUtils.hasText(request.getBatchCode()) && !request.getBatchCode().equals(batch.getBatchCode())) {
            if (cropBatchRepository.existsByBatchCode(request.getBatchCode())) {
                throw new DuplicateResourceException("Batch code is already in use");
            }
            batch.setBatchCode(request.getBatchCode());
        }

        applyRequest(batch, request, /* isCreate */ false);

        CropBatch saved = cropBatchRepository.save(batch);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public void deleteCropBatch(CustomUserDetails principal, UUID cropBatchId) {
        CropBatch batch = findBatchOrThrow(cropBatchId);
        OwnershipGuard.checkOwnerOrAdmin(batch.getFarm().getOwner().getId(), principal);
        cropBatchRepository.delete(batch);
    }

    private Farm findFarmOrThrow(UUID farmId) {
        return farmRepository.findById(farmId)
                .orElseThrow(() -> new ResourceNotFoundException("Farm not found"));
    }

    private CropProfile findCropProfileOrThrow(UUID cropProfileId) {
        return cropProfileRepository.findById(cropProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("Crop profile not found"));
    }

    private CropBatch findBatchOrThrow(UUID cropBatchId) {
        return cropBatchRepository.findById(cropBatchId)
                .orElseThrow(() -> new ResourceNotFoundException("Crop batch not found"));
    }

    private String resolveBatchCode(String requestedBatchCode, CropProfile cropProfile) {
        if (StringUtils.hasText(requestedBatchCode)) {
            if (cropBatchRepository.existsByBatchCode(requestedBatchCode)) {
                throw new DuplicateResourceException("Batch code is already in use");
            }
            return requestedBatchCode;
        }
        return generateUniqueBatchCode(cropProfile);
    }

    /**
     * Generates a human-friendly, effectively-unique batch code such as
     * "AF-TOM-2026-4F91A2", matching the format documented on CropBatch#batchCode.
     * A random suffix (rather than a sequential counter) is used deliberately: it
     * needs no extra table/lock to stay correct under concurrent batch creation,
     * at the cost of a (checked, retried) astronomically small collision chance.
     */
    private String generateUniqueBatchCode(CropProfile cropProfile) {
        String cropKey = cropProfile.getCropKey() == null ? "GEN" : cropProfile.getCropKey();
        String cropPrefix = cropKey.length() >= 3 ? cropKey.substring(0, 3).toUpperCase() : cropKey.toUpperCase();
        int year = LocalDate.now().getYear();

        for (int attempt = 0; attempt < MAX_BATCH_CODE_GENERATION_ATTEMPTS; attempt++) {
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
            String candidate = "AF-" + cropPrefix + "-" + year + "-" + suffix;
            if (!cropBatchRepository.existsByBatchCode(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique batch code, please try again");
    }

    private void applyRequest(CropBatch batch, CropBatchRequest request, boolean isCreate) {
        batch.setVariety(request.getVariety());
        batch.setQuantity(request.getQuantity());
        batch.setUnit(request.getUnit());
        batch.setHarvestDate(request.getHarvestDate());
        batch.setHarvestTime(request.getHarvestTime());
        batch.setMaturityStage(request.getMaturityStage());
        batch.setStorageLocation(request.getStorageLocation());
        batch.setStorageType(request.getStorageType());
        batch.setPackagingType(request.getPackagingType());
        batch.setVisibleDamage(request.isVisibleDamage());
        batch.setDamageNotes(request.getDamageNotes());
        batch.setTransportDurationHours(request.getTransportDurationHours());
        batch.setDestination(request.getDestination());
        batch.setNotes(request.getNotes());

        if (request.getStatus() != null) {
            batch.setStatus(request.getStatus());
        } else if (isCreate) {
            batch.setStatus(BatchStatus.ACTIVE);
        }
    }

    private CropBatchResponse toResponse(CropBatch batch) {
        return CropBatchResponse.builder()
                .id(batch.getId())
                .batchCode(batch.getBatchCode())
                .farmId(batch.getFarm().getId())
                .farmName(batch.getFarm().getName())
                .cropProfileId(batch.getCropProfile().getId())
                .cropKey(batch.getCropProfile().getCropKey())
                .cropDisplayName(batch.getCropProfile().getDisplayName())
                .variety(batch.getVariety())
                .quantity(batch.getQuantity())
                .unit(batch.getUnit())
                .harvestDate(batch.getHarvestDate())
                .harvestTime(batch.getHarvestTime())
                .maturityStage(batch.getMaturityStage())
                .storageLocation(batch.getStorageLocation())
                .storageType(batch.getStorageType())
                .packagingType(batch.getPackagingType())
                .visibleDamage(batch.isVisibleDamage())
                .damageNotes(batch.getDamageNotes())
                .transportDurationHours(batch.getTransportDurationHours())
                .destination(batch.getDestination())
                .notes(batch.getNotes())
                .status(batch.getStatus())
                .createdById(batch.getCreatedBy().getId())
                .createdByName(batch.getCreatedBy().getFullName())
                .createdAt(batch.getCreatedAt())
                .updatedAt(batch.getUpdatedAt())
                .build();
    }
}
