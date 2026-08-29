package com.agrifresh.repository;

import com.agrifresh.entity.Intervention;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface InterventionRepository extends JpaRepository<Intervention, UUID> {
    List<Intervention> findByCropBatchId(UUID cropBatchId);
}
