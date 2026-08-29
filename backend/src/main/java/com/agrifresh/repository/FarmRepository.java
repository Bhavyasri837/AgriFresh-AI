package com.agrifresh.repository;

import com.agrifresh.entity.Farm;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FarmRepository extends JpaRepository<Farm, UUID> {
    List<Farm> findByOwnerId(UUID ownerId);
}
