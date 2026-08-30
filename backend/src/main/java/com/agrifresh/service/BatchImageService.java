package com.agrifresh.service;

import com.agrifresh.dto.BatchImageRequest;
import com.agrifresh.dto.BatchImageResponse;
import com.agrifresh.security.CustomUserDetails;

import java.util.List;
import java.util.UUID;

public interface BatchImageService {

    BatchImageResponse addImage(CustomUserDetails principal, BatchImageRequest request);

    List<BatchImageResponse> listImagesForBatch(CustomUserDetails principal, UUID cropBatchId);

    BatchImageResponse getImage(CustomUserDetails principal, UUID imageId);

    void deleteImage(CustomUserDetails principal, UUID imageId);
}
