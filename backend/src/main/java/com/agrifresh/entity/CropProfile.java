package com.agrifresh.entity;

import com.agrifresh.entity.enums.SensitivityLevel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * Configurable, data-driven definition of a crop's post-harvest characteristics.
 *
 * This is the foundation the future PredictionEngine (Phase 4) and RecommendationEngine
 * (Phase 5) will read from, so that adding a new crop means adding a row/config, not
 * rewriting prediction code. No prediction calculations happen in Phase 1 — this entity
 * only stores the configuration.
 */
@Entity
@Table(
    name = "crop_profiles",
    indexes = {
        @Index(name = "idx_crop_profiles_crop_key", columnList = "crop_key", unique = true)
    }
)
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = false, of = "id")
public class CropProfile extends BaseEntity {

    /** Stable machine-readable key, e.g. "TOMATO", "MANGO". Used as a lookup key across the system. */
    @NotBlank
    @Size(max = 50)
    @Column(name = "crop_key", nullable = false, unique = true, length = 50)
    private String cropKey;

    @NotBlank
    @Size(max = 100)
    @Column(name = "display_name", nullable = false, length = 100)
    private String displayName;

    @Size(max = 50)
    @Column(name = "category", length = 50)
    private String category;

    @Column(name = "preferred_temp_min_c", precision = 5, scale = 2)
    private BigDecimal preferredTempMinC;

    @Column(name = "preferred_temp_max_c", precision = 5, scale = 2)
    private BigDecimal preferredTempMaxC;

    @Column(name = "preferred_humidity_min_pct", precision = 5, scale = 2)
    private BigDecimal preferredHumidityMinPct;

    @Column(name = "preferred_humidity_max_pct", precision = 5, scale = 2)
    private BigDecimal preferredHumidityMaxPct;

    @Enumerated(EnumType.STRING)
    @Column(name = "temperature_sensitivity", length = 20)
    private SensitivityLevel temperatureSensitivity;

    @Enumerated(EnumType.STRING)
    @Column(name = "humidity_sensitivity", length = 20)
    private SensitivityLevel humiditySensitivity;

    @Enumerated(EnumType.STRING)
    @Column(name = "damage_sensitivity", length = 20)
    private SensitivityLevel damageSensitivity;

    /** Typical remaining quality life range under acceptable conditions, in days. */
    @Column(name = "quality_life_min_days")
    private Integer qualityLifeMinDays;

    @Column(name = "quality_life_max_days")
    private Integer qualityLifeMaxDays;

    @Column(name = "storage_guidance", columnDefinition = "TEXT")
    private String storageGuidance;

    @Column(name = "transport_guidance", columnDefinition = "TEXT")
    private String transportGuidance;

    /** Spoilage-probability thresholds (0.00-1.00) that separate WATCH / ACT_SOON / ACT_NOW bands. */
    @Column(name = "risk_threshold_watch", precision = 4, scale = 3)
    private BigDecimal riskThresholdWatch;

    @Column(name = "risk_threshold_act_soon", precision = 4, scale = 3)
    private BigDecimal riskThresholdActSoon;

    @Column(name = "risk_threshold_act_now", precision = 4, scale = 3)
    private BigDecimal riskThresholdActNow;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;
}
