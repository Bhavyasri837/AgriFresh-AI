package com.agrifresh.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * A computed quality score (0-100) for a crop batch, with an optional component breakdown.
 * This is an estimate of produce condition, not a food-safety certification.
 * Calculation logic is implemented in Phase 4 — this entity is a data holder only.
 */
@Entity
@Table(
    name = "quality_scores",
    indexes = {
        @Index(name = "idx_quality_scores_crop_batch_id", columnList = "crop_batch_id")
    }
)
@Getter
@Setter
@ToString(exclude = "cropBatch")
@EqualsAndHashCode(callSuper = false, of = "id")
public class QualityScore extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "crop_batch_id", nullable = false)
    private CropBatch cropBatch;

    @NotNull
    @Min(0)
    @Max(100)
    @Column(name = "score", nullable = false)
    private Integer score;

    @Column(name = "freshness_component", precision = 5, scale = 2)
    private BigDecimal freshnessComponent;

    @Column(name = "maturity_component", precision = 5, scale = 2)
    private BigDecimal maturityComponent;

    @Column(name = "visual_condition_component", precision = 5, scale = 2)
    private BigDecimal visualConditionComponent;

    @Column(name = "environmental_exposure_component", precision = 5, scale = 2)
    private BigDecimal environmentalExposureComponent;

    @Column(name = "handling_damage_component", precision = 5, scale = 2)
    private BigDecimal handlingDamageComponent;

    @Column(name = "storage_component", precision = 5, scale = 2)
    private BigDecimal storageComponent;

    @Column(name = "transport_component", precision = 5, scale = 2)
    private BigDecimal transportComponent;

    @NotNull
    @Column(name = "computed_at", nullable = false)
    private Instant computedAt;
}
