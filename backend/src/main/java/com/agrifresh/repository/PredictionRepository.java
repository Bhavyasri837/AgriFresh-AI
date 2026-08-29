package com.agrifresh.repository;

import com.agrifresh.entity.Prediction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PredictionRepository extends JpaRepository<Prediction, UUID> {
    List<Prediction> findByCropBatchIdOrderByPredictedAtDesc(UUID cropBatchId);
}
