package com.agrifresh.repository;

import com.agrifresh.entity.QualityScore;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface QualityScoreRepository extends JpaRepository<QualityScore, UUID> {
    List<QualityScore> findByCropBatchIdOrderByComputedAtDesc(UUID cropBatchId);
}
