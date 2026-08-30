package com.agrifresh.service;

import com.agrifresh.dto.EnvironmentalReadingRequest;
import com.agrifresh.dto.EnvironmentalReadingResponse;
import com.agrifresh.security.CustomUserDetails;

import java.util.List;
import java.util.UUID;

public interface EnvironmentalReadingService {

    EnvironmentalReadingResponse addReading(CustomUserDetails principal, EnvironmentalReadingRequest request);

    List<EnvironmentalReadingResponse> listReadingsForBatch(CustomUserDetails principal, UUID cropBatchId);

    EnvironmentalReadingResponse getReading(CustomUserDetails principal, UUID readingId);

    void deleteReading(CustomUserDetails principal, UUID readingId);
}
