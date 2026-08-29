-- V5: Recommendations (rule-based, generated in Phase 5) and interventions
-- (actions farmers/workers actually took). Schema only - no engine logic yet.

CREATE TABLE recommendations (
    id             BINARY(16)   NOT NULL PRIMARY KEY,
    crop_batch_id  BINARY(16)   NOT NULL,
    category       VARCHAR(30)  NOT NULL,
    priority       VARCHAR(20)  NOT NULL,
    message        TEXT         NOT NULL,
    rationale      TEXT         NULL,
    created_at     TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at     TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_recommendations_crop_batch FOREIGN KEY (crop_batch_id) REFERENCES crop_batches (id) ON DELETE CASCADE,
    CONSTRAINT ck_recommendations_category CHECK (category IN
        ('STORAGE','SELL','TRANSPORT','PRIORITIZE','SEPARATE','MONITOR','PROCESS','SEEK_EXPERT_ASSISTANCE')),
    CONSTRAINT ck_recommendations_priority CHECK (priority IN ('PRIMARY','SECONDARY'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX idx_recommendations_crop_batch_id ON recommendations (crop_batch_id);

CREATE TABLE interventions (
    id                 BINARY(16)   NOT NULL PRIMARY KEY,
    crop_batch_id      BINARY(16)   NOT NULL,
    recommendation_id  BINARY(16)   NULL,
    action_type        VARCHAR(100) NOT NULL,
    notes              TEXT         NULL,
    performed_by       BINARY(16)   NULL,
    performed_at       TIMESTAMP(6) NOT NULL,
    created_at         TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at         TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_interventions_crop_batch FOREIGN KEY (crop_batch_id) REFERENCES crop_batches (id) ON DELETE CASCADE,
    CONSTRAINT fk_interventions_recommendation FOREIGN KEY (recommendation_id) REFERENCES recommendations (id) ON DELETE SET NULL,
    CONSTRAINT fk_interventions_performed_by FOREIGN KEY (performed_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX idx_interventions_crop_batch_id ON interventions (crop_batch_id);
CREATE INDEX idx_interventions_recommendation_id ON interventions (recommendation_id);
