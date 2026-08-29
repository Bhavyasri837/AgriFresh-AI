package com.agrifresh.entity;

import com.agrifresh.entity.enums.AlertSeverity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * An alert surfaced to a user (e.g. "Batch AF-TOM-2026-000102 risk increased to ACT NOW").
 * Alert-generation logic (thresholds, triggers) is a later phase (Phase 9); this entity
 * is a data holder only in Phase 1.
 */
@Entity
@Table(
    name = "alerts",
    indexes = {
        @Index(name = "idx_alerts_user_id", columnList = "user_id"),
        @Index(name = "idx_alerts_crop_batch_id", columnList = "crop_batch_id"),
        @Index(name = "idx_alerts_is_read", columnList = "is_read")
    }
)
@Getter
@Setter
@ToString(exclude = {"user", "cropBatch"})
@EqualsAndHashCode(callSuper = false, of = "id")
public class Alert extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** Optional — an alert may relate to a specific batch, or be account/system-level. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "crop_batch_id")
    private CropBatch cropBatch;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 20)
    private AlertSeverity severity;

    @NotBlank
    @Size(max = 200)
    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "message", columnDefinition = "TEXT")
    private String message;

    @Column(name = "is_read", nullable = false)
    private boolean read = false;
}
