package com.agrifresh.repository;

import com.agrifresh.entity.BatchImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BatchImageRepository extends JpaRepository<BatchImage, UUID> {
    List<BatchImage> findByCropBatchId(UUID cropBatchId);
}
