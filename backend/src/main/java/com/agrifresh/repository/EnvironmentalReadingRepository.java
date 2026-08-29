package com.agrifresh.repository;

import com.agrifresh.entity.EnvironmentalReading;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EnvironmentalReadingRepository extends JpaRepository<EnvironmentalReading, UUID> {
    List<EnvironmentalReading> findByCropBatchIdOrderByRecordedAtDesc(UUID cropBatchId);
}
