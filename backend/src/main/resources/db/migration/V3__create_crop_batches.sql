-- V3: Crop batches (the central tracked entity) and their images.
-- Full batch CRUD endpoints arrive in Phase 3; this migration only creates the schema.

CREATE TABLE crop_batches (
    id                        BINARY(16)    NOT NULL PRIMARY KEY,
    batch_code                VARCHAR(40)   NOT NULL,
    farm_id                   BINARY(16)    NOT NULL,
    crop_profile_id           BINARY(16)    NOT NULL,
    variety                   VARCHAR(100)  NULL,
    quantity                  DECIMAL(10,2) NOT NULL,
    unit                      VARCHAR(20)   NOT NULL,
    harvest_date              DATE          NOT NULL,
    harvest_time              TIME          NULL,
    maturity_stage            VARCHAR(20)   NULL,
    storage_location          VARCHAR(150)  NULL,
    storage_type              VARCHAR(30)   NULL,
    packaging_type            VARCHAR(30)   NULL,
    visible_damage            TINYINT(1)    NOT NULL DEFAULT 0,
    damage_notes              TEXT          NULL,
    transport_duration_hours  DECIMAL(6,2)  NULL,
    destination               VARCHAR(150)  NULL,
    notes                     TEXT          NULL,
    status                    VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    created_by                BINARY(16)    NOT NULL,
    created_at                TIMESTAMP(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at                TIMESTAMP(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_crop_batches_batch_code UNIQUE (batch_code),
    CONSTRAINT fk_crop_batches_farm FOREIGN KEY (farm_id) REFERENCES farms (id) ON DELETE CASCADE,
    CONSTRAINT fk_crop_batches_crop_profile FOREIGN KEY (crop_profile_id) REFERENCES crop_profiles (id) ON DELETE RESTRICT,
    CONSTRAINT fk_crop_batches_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT ck_crop_batches_quantity_positive CHECK (quantity > 0),
    CONSTRAINT ck_crop_batches_status CHECK (status IN ('ACTIVE','MONITORING','IN_TRANSIT','SOLD','PROCESSED','DISPOSED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX idx_crop_batches_farm_id ON crop_batches (farm_id);
CREATE INDEX idx_crop_batches_crop_profile_id ON crop_batches (crop_profile_id);
CREATE INDEX idx_crop_batches_status ON crop_batches (status);

CREATE TABLE batch_images (
    id             BINARY(16)   NOT NULL PRIMARY KEY,
    crop_batch_id  BINARY(16)   NOT NULL,
    image_path     VARCHAR(500) NOT NULL,
    uploaded_by    BINARY(16)   NULL,
    captured_at    TIMESTAMP(6) NULL,
    created_at     TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at     TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_batch_images_crop_batch FOREIGN KEY (crop_batch_id) REFERENCES crop_batches (id) ON DELETE CASCADE,
    CONSTRAINT fk_batch_images_uploaded_by FOREIGN KEY (uploaded_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX idx_batch_images_crop_batch_id ON batch_images (crop_batch_id);
