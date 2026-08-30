package com.agrifresh.dto;

import com.agrifresh.entity.enums.BatchStatus;
import com.agrifresh.entity.enums.MaturityStage;
import com.agrifresh.entity.enums.PackagingType;
import com.agrifresh.entity.enums.QuantityUnit;
import com.agrifresh.entity.enums.StorageType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CropBatchRequest {

    @NotNull(message = "Farm is required")
    private UUID farmId;

    @NotNull(message = "Crop profile is required")
    private UUID cropProfileId;

    /** Optional: if omitted, the server generates a unique human-friendly batch code. */
    @Size(max = 40, message = "Batch code must not exceed 40 characters")
    private String batchCode;

    @Size(max = 100, message = "Variety must not exceed 100 characters")
    private String variety;

    @NotNull(message = "Quantity is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Quantity must be greater than 0")
    private BigDecimal quantity;

    @NotNull(message = "Unit is required")
    private QuantityUnit unit;

    @NotNull(message = "Harvest date is required")
    @PastOrPresent(message = "Harvest date cannot be in the future")
    private LocalDate harvestDate;

    private LocalTime harvestTime;

    private MaturityStage maturityStage;

    @Size(max = 150, message = "Storage location must not exceed 150 characters")
    private String storageLocation;

    private StorageType storageType;

    private PackagingType packagingType;

    private boolean visibleDamage;

    private String damageNotes;

    @DecimalMin(value = "0.0", message = "Transport duration cannot be negative")
    private BigDecimal transportDurationHours;

    @Size(max = 150, message = "Destination must not exceed 150 characters")
    private String destination;

    private String notes;

    /** Optional on create (defaults to ACTIVE); used on update to transition status. */
    private BatchStatus status;
}
