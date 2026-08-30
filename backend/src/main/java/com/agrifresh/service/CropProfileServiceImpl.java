package com.agrifresh.service;

import com.agrifresh.dto.CropProfileResponse;
import com.agrifresh.entity.CropProfile;
import com.agrifresh.exception.ResourceNotFoundException;
import com.agrifresh.repository.CropProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CropProfileServiceImpl implements CropProfileService {

    private final CropProfileRepository cropProfileRepository;

    public CropProfileServiceImpl(CropProfileRepository cropProfileRepository) {
        this.cropProfileRepository = cropProfileRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CropProfileResponse> listActiveCropProfiles() {
        return cropProfileRepository.findByActiveTrue().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public CropProfileResponse getCropProfile(UUID id) {
        CropProfile cropProfile = cropProfileRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Crop profile not found"));
        return toResponse(cropProfile);
    }

    @Override
    @Transactional(readOnly = true)
    public CropProfileResponse getCropProfileByKey(String cropKey) {
        CropProfile cropProfile = cropProfileRepository.findByCropKey(cropKey)
                .orElseThrow(() -> new ResourceNotFoundException("Crop profile not found for key: " + cropKey));
        return toResponse(cropProfile);
    }

    private CropProfileResponse toResponse(CropProfile cropProfile) {
        return CropProfileResponse.builder()
                .id(cropProfile.getId())
                .cropKey(cropProfile.getCropKey())
                .displayName(cropProfile.getDisplayName())
                .category(cropProfile.getCategory())
                .preferredTempMinC(cropProfile.getPreferredTempMinC())
                .preferredTempMaxC(cropProfile.getPreferredTempMaxC())
                .preferredHumidityMinPct(cropProfile.getPreferredHumidityMinPct())
                .preferredHumidityMaxPct(cropProfile.getPreferredHumidityMaxPct())
                .temperatureSensitivity(cropProfile.getTemperatureSensitivity())
                .humiditySensitivity(cropProfile.getHumiditySensitivity())
                .damageSensitivity(cropProfile.getDamageSensitivity())
                .qualityLifeMinDays(cropProfile.getQualityLifeMinDays())
                .qualityLifeMaxDays(cropProfile.getQualityLifeMaxDays())
                .storageGuidance(cropProfile.getStorageGuidance())
                .transportGuidance(cropProfile.getTransportGuidance())
                .riskThresholdWatch(cropProfile.getRiskThresholdWatch())
                .riskThresholdActSoon(cropProfile.getRiskThresholdActSoon())
                .riskThresholdActNow(cropProfile.getRiskThresholdActNow())
                .active(cropProfile.isActive())
                .build();
    }
}
