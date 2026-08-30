package com.agrifresh.service;

import com.agrifresh.dto.FarmRequest;
import com.agrifresh.dto.FarmResponse;
import com.agrifresh.security.CustomUserDetails;

import java.util.List;
import java.util.UUID;

public interface FarmService {

    FarmResponse createFarm(CustomUserDetails principal, FarmRequest request);

    List<FarmResponse> listMyFarms(CustomUserDetails principal);

    FarmResponse getFarm(CustomUserDetails principal, UUID farmId);

    FarmResponse updateFarm(CustomUserDetails principal, UUID farmId, FarmRequest request);

    void deleteFarm(CustomUserDetails principal, UUID farmId);
}
