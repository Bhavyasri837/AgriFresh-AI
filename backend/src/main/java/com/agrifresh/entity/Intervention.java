package com.agrifresh.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

import java.time.Instant;

/**
 * A record of an action actually taken on a batch (e.g. moved to cold storage,
 * separated damaged produce, dispatched for sale), optionally linked back to the
 * recommendation that prompted it. Used later for outcome tracking and loss prevention
 * reporting; no reporting logic exists yet in Phase 1.
 */
@Entity
@Table(
    name = "interventions",
    indexes = {
        @Index(name = "idx_interventions_crop_batch_id", columnList = "crop_batch_id"),
        @Index(name = "idx_interventions_recommendation_id", columnList = "recommendation_id")
    }
)
@Getter
@Setter
@ToString(exclude = {"cropBatch", "recommendation", "performedBy"})
@EqualsAndHashCode(callSuper = false, of = "id")
public class Intervention extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "crop_batch_id", nullable = false)
    private CropBatch cropBatch;

    /** Optional — the recommendation this intervention was taken in response to, if any. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recommendation_id")
    private Recommendation recommendation;

    @NotBlank
    @Size(max = 100)
    @Column(name = "action_type", nullable = false, length = 100)
    private String actionType;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "performed_by")
    private User performedBy;

    @NotNull
    @Column(name = "performed_at", nullable = false)
    private Instant performedAt;
}
