package com.agrifresh.dto;

import com.agrifresh.entity.enums.BatchStatus;
import com.agrifresh.entity.enums.MaturityStage;
import com.agrifresh.entity.enums.PackagingType;
import com.agrifresh.entity.enums.QuantityUnit;
import com.agrifresh.entity.enums.StorageType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CropBatchResponse {

    private UUID id;
    private String batchCode;

    private UUID farmId;
    private String farmName;

    private UUID cropProfileId;
    private String cropKey;
    private String cropDisplayName;

    private String variety;
    private BigDecimal quantity;
    private QuantityUnit unit;
    private LocalDate harvestDate;
    private LocalTime harvestTime;
    private MaturityStage maturityStage;
    private String storageLocation;
    private StorageType storageType;
    private PackagingType packagingType;
    private boolean visibleDamage;
    private String damageNotes;
    private BigDecimal transportDurationHours;
    private String destination;
    private String notes;
    private BatchStatus status;

    private UUID createdById;
    private String createdByName;

    private Instant createdAt;
    private Instant updatedAt;
}
