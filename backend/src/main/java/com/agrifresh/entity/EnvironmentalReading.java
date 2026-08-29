package com.agrifresh.entity;

import com.agrifresh.entity.enums.ReadingSource;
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
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * A single temperature/humidity data point associated with a crop batch, either entered
 * manually, pulled from a weather API (Phase 9), or in future from an optional sensor.
 * Sensors are never required by the system.
 */
@Entity
@Table(
    name = "environmental_readings",
    indexes = {
        @Index(name = "idx_env_readings_crop_batch_id", columnList = "crop_batch_id"),
        @Index(name = "idx_env_readings_recorded_at", columnList = "recorded_at")
    }
)
@Getter
@Setter
@ToString(exclude = "cropBatch")
@EqualsAndHashCode(callSuper = false, of = "id")
public class EnvironmentalReading extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "crop_batch_id", nullable = false)
    private CropBatch cropBatch;

    @Column(name = "temperature_c", precision = 5, scale = 2)
    private BigDecimal temperatureC;

    @Column(name = "humidity_pct", precision = 5, scale = 2)
    private BigDecimal humidityPct;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 20)
    private ReadingSource source;

    @NotNull
    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;
}
