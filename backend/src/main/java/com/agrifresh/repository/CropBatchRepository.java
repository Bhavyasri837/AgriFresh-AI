package com.agrifresh.repository;

import com.agrifresh.entity.CropBatch;
import com.agrifresh.entity.enums.BatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CropBatchRepository extends JpaRepository<CropBatch, UUID> {
    Optional<CropBatch> findByBatchCode(String batchCode);
    boolean existsByBatchCode(String batchCode);
    List<CropBatch> findByFarmId(UUID farmId);
    List<CropBatch> findByStatus(BatchStatus status);

    /** All batches across every farm owned by the given user - used to list "my batches". */
    List<CropBatch> findByFarm_Owner_Id(UUID ownerId);
}
