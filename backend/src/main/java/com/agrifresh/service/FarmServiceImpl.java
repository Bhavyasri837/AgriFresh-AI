package com.agrifresh.service;

import com.agrifresh.dto.FarmRequest;
import com.agrifresh.dto.FarmResponse;
import com.agrifresh.entity.Farm;
import com.agrifresh.entity.User;
import com.agrifresh.exception.ResourceNotFoundException;
import com.agrifresh.repository.FarmRepository;
import com.agrifresh.repository.UserRepository;
import com.agrifresh.security.CustomUserDetails;
import com.agrifresh.security.OwnershipGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class FarmServiceImpl implements FarmService {

    private final FarmRepository farmRepository;
    private final UserRepository userRepository;

    public FarmServiceImpl(FarmRepository farmRepository, UserRepository userRepository) {
        this.farmRepository = farmRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public FarmResponse createFarm(CustomUserDetails principal, FarmRequest request) {
        User owner = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Farm farm = new Farm();
        farm.setOwner(owner);
        applyRequest(farm, request);

        Farm saved = farmRepository.save(farm);
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FarmResponse> listMyFarms(CustomUserDetails principal) {
        return farmRepository.findByOwnerId(principal.getId()).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public FarmResponse getFarm(CustomUserDetails principal, UUID farmId) {
        Farm farm = findFarmOrThrow(farmId);
        OwnershipGuard.checkOwnerOrAdmin(farm.getOwner().getId(), principal);
        return toResponse(farm);
    }

    @Override
    @Transactional
    public FarmResponse updateFarm(CustomUserDetails principal, UUID farmId, FarmRequest request) {
        Farm farm = findFarmOrThrow(farmId);
        OwnershipGuard.checkOwnerOrAdmin(farm.getOwner().getId(), principal);

        applyRequest(farm, request);

        Farm saved = farmRepository.save(farm);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public void deleteFarm(CustomUserDetails principal, UUID farmId) {
        Farm farm = findFarmOrThrow(farmId);
        OwnershipGuard.checkOwnerOrAdmin(farm.getOwner().getId(), principal);
        farmRepository.delete(farm);
    }

    private Farm findFarmOrThrow(UUID farmId) {
        return farmRepository.findById(farmId)
                .orElseThrow(() -> new ResourceNotFoundException("Farm not found"));
    }

    private void applyRequest(Farm farm, FarmRequest request) {
        farm.setName(request.getName().trim());
        farm.setVillage(request.getVillage());
        farm.setDistrict(request.getDistrict());
        farm.setState(request.getState());
        farm.setPincode(request.getPincode());
        farm.setLatitude(request.getLatitude());
        farm.setLongitude(request.getLongitude());
    }

    private FarmResponse toResponse(Farm farm) {
        return FarmResponse.builder()
                .id(farm.getId())
                .ownerId(farm.getOwner().getId())
                .ownerFullName(farm.getOwner().getFullName())
                .name(farm.getName())
                .village(farm.getVillage())
                .district(farm.getDistrict())
                .state(farm.getState())
                .pincode(farm.getPincode())
                .latitude(farm.getLatitude())
                .longitude(farm.getLongitude())
                .createdAt(farm.getCreatedAt())
                .updatedAt(farm.getUpdatedAt())
                .build();
    }
}
