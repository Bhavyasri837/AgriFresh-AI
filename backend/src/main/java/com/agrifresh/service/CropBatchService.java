package com.agrifresh.service;

import com.agrifresh.dto.CropBatchRequest;
import com.agrifresh.dto.CropBatchResponse;
import com.agrifresh.security.CustomUserDetails;

import java.util.List;
import java.util.UUID;

public interface CropBatchService {

    CropBatchResponse createCropBatch(CustomUserDetails principal, CropBatchRequest request);

    List<CropBatchResponse> listMyCropBatches(CustomUserDetails principal);

    List<CropBatchResponse> listCropBatchesForFarm(CustomUserDetails principal, UUID farmId);

    CropBatchResponse getCropBatch(CustomUserDetails principal, UUID cropBatchId);

    CropBatchResponse updateCropBatch(CustomUserDetails principal, UUID cropBatchId, CropBatchRequest request);

    void deleteCropBatch(CustomUserDetails principal, UUID cropBatchId);
}
