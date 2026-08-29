package com.agrifresh.repository;

import com.agrifresh.entity.CropProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CropProfileRepository extends JpaRepository<CropProfile, UUID> {
    Optional<CropProfile> findByCropKey(String cropKey);
    List<CropProfile> findByActiveTrue();
}
