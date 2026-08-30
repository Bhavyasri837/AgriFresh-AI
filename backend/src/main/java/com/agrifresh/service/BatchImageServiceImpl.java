package com.agrifresh.service;

import com.agrifresh.dto.BatchImageRequest;
import com.agrifresh.dto.BatchImageResponse;
import com.agrifresh.entity.BatchImage;
import com.agrifresh.entity.CropBatch;
import com.agrifresh.entity.User;
import com.agrifresh.exception.ResourceNotFoundException;
import com.agrifresh.repository.BatchImageRepository;
import com.agrifresh.repository.CropBatchRepository;
import com.agrifresh.repository.UserRepository;
import com.agrifresh.security.CustomUserDetails;
import com.agrifresh.security.OwnershipGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class BatchImageServiceImpl implements BatchImageService {

    private final BatchImageRepository batchImageRepository;
    private final CropBatchRepository cropBatchRepository;
    private final UserRepository userRepository;

    public BatchImageServiceImpl(BatchImageRepository batchImageRepository,
                                  CropBatchRepository cropBatchRepository,
                                  UserRepository userRepository) {
        this.batchImageRepository = batchImageRepository;
        this.cropBatchRepository = cropBatchRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public BatchImageResponse addImage(CustomUserDetails principal, BatchImageRequest request) {
        CropBatch cropBatch = findBatchOrThrow(request.getCropBatchId());
        OwnershipGuard.checkOwnerOrAdmin(cropBatch.getFarm().getOwner().getId(), principal);

        User uploadedBy = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        BatchImage image = new BatchImage();
        image.setCropBatch(cropBatch);
        image.setImagePath(request.getImagePath());
        image.setUploadedBy(uploadedBy);
        image.setCapturedAt(request.getCapturedAt());

        BatchImage saved = batchImageRepository.save(image);
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BatchImageResponse> listImagesForBatch(CustomUserDetails principal, UUID cropBatchId) {
        CropBatch cropBatch = findBatchOrThrow(cropBatchId);
        OwnershipGuard.checkOwnerOrAdmin(cropBatch.getFarm().getOwner().getId(), principal);

        return batchImageRepository.findByCropBatchId(cropBatchId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public BatchImageResponse getImage(CustomUserDetails principal, UUID imageId) {
        BatchImage image = findImageOrThrow(imageId);
        OwnershipGuard.checkOwnerOrAdmin(image.getCropBatch().getFarm().getOwner().getId(), principal);
        return toResponse(image);
    }

    @Override
    @Transactional
    public void deleteImage(CustomUserDetails principal, UUID imageId) {
        BatchImage image = findImageOrThrow(imageId);
        OwnershipGuard.checkOwnerOrAdmin(image.getCropBatch().getFarm().getOwner().getId(), principal);
        batchImageRepository.delete(image);
    }

    private CropBatch findBatchOrThrow(UUID cropBatchId) {
        return cropBatchRepository.findById(cropBatchId)
                .orElseThrow(() -> new ResourceNotFoundException("Crop batch not found"));
    }

    private BatchImage findImageOrThrow(UUID imageId) {
        return batchImageRepository.findById(imageId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch image not found"));
    }

    private BatchImageResponse toResponse(BatchImage image) {
        return BatchImageResponse.builder()
                .id(image.getId())
                .cropBatchId(image.getCropBatch().getId())
                .imagePath(image.getImagePath())
                .uploadedById(image.getUploadedBy() == null ? null : image.getUploadedBy().getId())
                .uploadedByName(image.getUploadedBy() == null ? null : image.getUploadedBy().getFullName())
                .capturedAt(image.getCapturedAt())
                .createdAt(image.getCreatedAt())
                .build();
    }
}
