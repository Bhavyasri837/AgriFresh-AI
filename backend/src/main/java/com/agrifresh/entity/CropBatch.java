package com.agrifresh.entity;

import com.agrifresh.entity.enums.BatchStatus;
import com.agrifresh.entity.enums.MaturityStage;
import com.agrifresh.entity.enums.PackagingType;
import com.agrifresh.entity.enums.QuantityUnit;
import com.agrifresh.entity.enums.StorageType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * A tracked batch of harvested produce. This entity captures everything the future
 * PredictionEngine, RecommendationEngine, and What-If Simulator will read as input.
 * No prediction/recommendation logic runs against it yet (Phase 4/5/6).
 */
@Entity
@Table(
    name = "crop_batches",
    indexes = {
        @Index(name = "idx_crop_batches_batch_code", columnList = "batch_code", unique = true),
        @Index(name = "idx_crop_batches_farm_id", columnList = "farm_id"),
        @Index(name = "idx_crop_batches_crop_profile_id", columnList = "crop_profile_id"),
        @Index(name = "idx_crop_batches_status", columnList = "status")
    }
)
@Getter
@Setter
@ToString(exclude = {"farm", "cropProfile", "createdBy"})
@EqualsAndHashCode(callSuper = false, of = "id")
public class CropBatch extends BaseEntity {

    /** Human-friendly unique identifier, e.g. "AF-TOM-2026-000102". Also used for QR lookup (Phase 10). */
    @NotBlank
    @Size(max = 40)
    @Column(name = "batch_code", nullable = false, unique = true, length = 40)
    private String batchCode;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "farm_id", nullable = false)
    private Farm farm;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "crop_profile_id", nullable = false)
    private CropProfile cropProfile;

    @Size(max = 100)
    @Column(name = "variety", length = 100)
    private String variety;

    @NotNull
    @DecimalMin(value = "0.0", inclusive = false)
    @Column(name = "quantity", nullable = false, precision = 10, scale = 2)
    private BigDecimal quantity;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "unit", nullable = false, length = 20)
    private QuantityUnit unit;

    @NotNull
    @Column(name = "harvest_date", nullable = false)
    private LocalDate harvestDate;

    @Column(name = "harvest_time")
    private LocalTime harvestTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "maturity_stage", length = 20)
    private MaturityStage maturityStage;

    @Size(max = 150)
    @Column(name = "storage_location", length = 150)
    private String storageLocation;

    @Enumerated(EnumType.STRING)
    @Column(name = "storage_type", length = 30)
    private StorageType storageType;

    @Enumerated(EnumType.STRING)
    @Column(name = "packaging_type", length = 30)
    private PackagingType packagingType;

    @Column(name = "visible_damage", nullable = false)
    private boolean visibleDamage = false;

    @Column(name = "damage_notes", columnDefinition = "TEXT")
    private String damageNotes;

    @DecimalMin(value = "0.0")
    @Column(name = "transport_duration_hours", precision = 6, scale = 2)
    private BigDecimal transportDurationHours;

    @Size(max = 150)
    @Column(name = "destination", length = 150)
    private String destination;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private BatchStatus status = BatchStatus.ACTIVE;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;
}
