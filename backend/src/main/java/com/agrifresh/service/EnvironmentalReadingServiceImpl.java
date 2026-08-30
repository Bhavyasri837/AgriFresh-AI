package com.agrifresh.service;

import com.agrifresh.dto.EnvironmentalReadingRequest;
import com.agrifresh.dto.EnvironmentalReadingResponse;
import com.agrifresh.entity.CropBatch;
import com.agrifresh.entity.EnvironmentalReading;
import com.agrifresh.exception.ResourceNotFoundException;
import com.agrifresh.repository.CropBatchRepository;
import com.agrifresh.repository.EnvironmentalReadingRepository;
import com.agrifresh.security.CustomUserDetails;
import com.agrifresh.security.OwnershipGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class EnvironmentalReadingServiceImpl implements EnvironmentalReadingService {

    private final EnvironmentalReadingRepository environmentalReadingRepository;
    private final CropBatchRepository cropBatchRepository;

    public EnvironmentalReadingServiceImpl(EnvironmentalReadingRepository environmentalReadingRepository,
                                            CropBatchRepository cropBatchRepository) {
        this.environmentalReadingRepository = environmentalReadingRepository;
        this.cropBatchRepository = cropBatchRepository;
    }

    @Override
    @Transactional
    public EnvironmentalReadingResponse addReading(CustomUserDetails principal, EnvironmentalReadingRequest request) {
        CropBatch cropBatch = findBatchOrThrow(request.getCropBatchId());
        OwnershipGuard.checkOwnerOrAdmin(cropBatch.getFarm().getOwner().getId(), principal);

        EnvironmentalReading reading = new EnvironmentalReading();
        reading.setCropBatch(cropBatch);
        reading.setTemperatureC(request.getTemperatureC());
        reading.setHumidityPct(request.getHumidityPct());
        reading.setSource(request.getSource());
        reading.setRecordedAt(request.getRecordedAt() == null ? Instant.now() : request.getRecordedAt());

        EnvironmentalReading saved = environmentalReadingRepository.save(reading);
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EnvironmentalReadingResponse> listReadingsForBatch(CustomUserDetails principal, UUID cropBatchId) {
        CropBatch cropBatch = findBatchOrThrow(cropBatchId);
        OwnershipGuard.checkOwnerOrAdmin(cropBatch.getFarm().getOwner().getId(), principal);

        return environmentalReadingRepository.findByCropBatchIdOrderByRecordedAtDesc(cropBatchId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public EnvironmentalReadingResponse getReading(CustomUserDetails principal, UUID readingId) {
        EnvironmentalReading reading = findReadingOrThrow(readingId);
        OwnershipGuard.checkOwnerOrAdmin(reading.getCropBatch().getFarm().getOwner().getId(), principal);
        return toResponse(reading);
    }

    @Override
    @Transactional
    public void deleteReading(CustomUserDetails principal, UUID readingId) {
        EnvironmentalReading reading = findReadingOrThrow(readingId);
        OwnershipGuard.checkOwnerOrAdmin(reading.getCropBatch().getFarm().getOwner().getId(), principal);
        environmentalReadingRepository.delete(reading);
    }

    private CropBatch findBatchOrThrow(UUID cropBatchId) {
        return cropBatchRepository.findById(cropBatchId)
                .orElseThrow(() -> new ResourceNotFoundException("Crop batch not found"));
    }

    private EnvironmentalReading findReadingOrThrow(UUID readingId) {
        return environmentalReadingRepository.findById(readingId)
                .orElseThrow(() -> new ResourceNotFoundException("Environmental reading not found"));
    }

    private EnvironmentalReadingResponse toResponse(EnvironmentalReading reading) {
        return EnvironmentalReadingResponse.builder()
                .id(reading.getId())
                .cropBatchId(reading.getCropBatch().getId())
                .temperatureC(reading.getTemperatureC())
                .humidityPct(reading.getHumidityPct())
                .source(reading.getSource())
                .recordedAt(reading.getRecordedAt())
                .createdAt(reading.getCreatedAt())
                .build();
    }
}
