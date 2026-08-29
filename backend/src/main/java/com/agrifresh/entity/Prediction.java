package com.agrifresh.entity;

import com.agrifresh.entity.enums.QualityTrend;
import com.agrifresh.entity.enums.RiskLevel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * A single prediction run's output for a crop batch.
 *
 * IMPORTANT (Phase 1 scope): this is a data-holder only. No prediction calculation
 * exists yet — the PredictionEngine abstraction and its BaselinePredictionEngine
 * implementation are built in Phase 4. `engineVersion` exists so that, once Phase 4
 * lands, every stored prediction can be traced to the (transparent, rule-based)
 * engine that produced it — never mislabeled as a trained ML model unless it is one.
 */
@Entity
@Table(
    name = "predictions",
    indexes = {
        @Index(name = "idx_predictions_crop_batch_id", columnList = "crop_batch_id"),
        @Index(name = "idx_predictions_predicted_at", columnList = "predicted_at")
    }
)
@Getter
@Setter
@ToString(exclude = "cropBatch")
@EqualsAndHashCode(callSuper = false, of = "id")
public class Prediction extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "crop_batch_id", nullable = false)
    private CropBatch cropBatch;

    /** Estimated probability (0.0000-1.0000) of significant spoilage within 24 hours. */
    @Column(name = "spoilage_probability_24h", precision = 5, scale = 4)
    private BigDecimal spoilageProbability24h;

    @Column(name = "spoilage_probability_48h", precision = 5, scale = 4)
    private BigDecimal spoilageProbability48h;

    @Column(name = "spoilage_probability_72h", precision = 5, scale = 4)
    private BigDecimal spoilageProbability72h;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_level", length = 20)
    private RiskLevel riskLevel;

    /** Model/engine confidence (0.0000-1.0000), never presented to farmers as a guarantee. */
    @Column(name = "confidence", precision = 5, scale = 4)
    private BigDecimal confidence;

    @Enumerated(EnumType.STRING)
    @Column(name = "quality_trend", length = 20)
    private QualityTrend qualityTrend;

    /** Identifies which prediction engine implementation/version produced this row. */
    @Size(max = 50)
    @Column(name = "engine_version", length = 50)
    private String engineVersion;

    /** Estimated remaining quality life range in days. Never presented as an exact shelf-life guarantee. */
    @Column(name = "remaining_quality_life_min_days")
    private Integer remainingQualityLifeMinDays;

    @Column(name = "remaining_quality_life_max_days")
    private Integer remainingQualityLifeMaxDays;

    @Column(name = "remaining_quality_life_confidence", precision = 5, scale = 4)
    private BigDecimal remainingQualityLifeConfidence;

    @NotNull
    @Column(name = "predicted_at", nullable = false)
    private Instant predictedAt;
}
