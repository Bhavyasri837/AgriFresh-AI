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
 * A photo attached to a crop batch. Storage of the actual file (local disk / S3 / etc.) is
 * a Phase 9 concern (the `storage` package); this entity only tracks metadata and a
 * reference path/URL. Computer-vision analysis (Phase 9) is not implemented yet.
 */
@Entity
@Table(
    name = "batch_images",
    indexes = {
        @Index(name = "idx_batch_images_crop_batch_id", columnList = "crop_batch_id")
    }
)
@Getter
@Setter
@ToString(exclude = {"cropBatch", "uploadedBy"})
@EqualsAndHashCode(callSuper = false, of = "id")
public class BatchImage extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "crop_batch_id", nullable = false)
    private CropBatch cropBatch;

    @NotBlank
    @Size(max = 500)
    @Column(name = "image_path", nullable = false, length = 500)
    private String imagePath;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by")
    private User uploadedBy;

    @Column(name = "captured_at")
    private Instant capturedAt;
}
