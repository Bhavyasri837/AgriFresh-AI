-- V4: Environmental readings feeding the future prediction engine, plus the
-- predictions and quality_scores tables themselves. No calculation logic exists
-- yet (Phase 4) - this migration only creates the schema those calculations will write to.

CREATE TABLE environmental_readings (
    id             BINARY(16)   NOT NULL PRIMARY KEY,
    crop_batch_id  BINARY(16)   NOT NULL,
    temperature_c  DECIMAL(5,2) NULL,
    humidity_pct   DECIMAL(5,2) NULL,
    source         VARCHAR(20)  NOT NULL,
    recorded_at    TIMESTAMP(6) NOT NULL,
    created_at     TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at     TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_env_readings_crop_batch FOREIGN KEY (crop_batch_id) REFERENCES crop_batches (id) ON DELETE CASCADE,
    CONSTRAINT ck_env_readings_source CHECK (source IN ('MANUAL','WEATHER_API','SENSOR'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX idx_env_readings_crop_batch_id ON environmental_readings (crop_batch_id);
CREATE INDEX idx_env_readings_recorded_at ON environmental_readings (recorded_at);

CREATE TABLE predictions (
    id                                BINARY(16)   NOT NULL PRIMARY KEY,
    crop_batch_id                     BINARY(16)   NOT NULL,
    spoilage_probability_24h          DECIMAL(5,4) NULL,
    spoilage_probability_48h          DECIMAL(5,4) NULL,
    spoilage_probability_72h          DECIMAL(5,4) NULL,
    risk_level                        VARCHAR(20)  NULL,
    confidence                        DECIMAL(5,4) NULL,
    quality_trend                     VARCHAR(20)  NULL,
    engine_version                    VARCHAR(50)  NULL,
    remaining_quality_life_min_days   INT          NULL,
    remaining_quality_life_max_days   INT          NULL,
    remaining_quality_life_confidence DECIMAL(5,4) NULL,
    predicted_at                      TIMESTAMP(6) NOT NULL,
    created_at                        TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at                        TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_predictions_crop_batch FOREIGN KEY (crop_batch_id) REFERENCES crop_batches (id) ON DELETE CASCADE,
    CONSTRAINT ck_predictions_risk_level CHECK (risk_level IN ('GOOD','WATCH','ACT_SOON','ACT_NOW') OR risk_level IS NULL),
    CONSTRAINT ck_predictions_quality_trend CHECK (quality_trend IN ('IMPROVING','STABLE','DECLINING') OR quality_trend IS NULL)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX idx_predictions_crop_batch_id ON predictions (crop_batch_id);
CREATE INDEX idx_predictions_predicted_at ON predictions (predicted_at);

CREATE TABLE quality_scores (
    id                                BINARY(16)   NOT NULL PRIMARY KEY,
    crop_batch_id                     BINARY(16)   NOT NULL,
    score                             INT          NOT NULL,
    freshness_component               DECIMAL(5,2) NULL,
    maturity_component                DECIMAL(5,2) NULL,
    visual_condition_component        DECIMAL(5,2) NULL,
    environmental_exposure_component  DECIMAL(5,2) NULL,
    handling_damage_component         DECIMAL(5,2) NULL,
    storage_component                 DECIMAL(5,2) NULL,
    transport_component               DECIMAL(5,2) NULL,
    computed_at                       TIMESTAMP(6) NOT NULL,
    created_at                        TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at                        TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_quality_scores_crop_batch FOREIGN KEY (crop_batch_id) REFERENCES crop_batches (id) ON DELETE CASCADE,
    CONSTRAINT ck_quality_scores_range CHECK (score >= 0 AND score <= 100)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX idx_quality_scores_crop_batch_id ON quality_scores (crop_batch_id);
