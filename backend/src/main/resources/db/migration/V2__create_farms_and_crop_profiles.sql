-- V2: Farms (owned by users) and crop profiles (configurable per-crop parameters
-- consumed later by the PredictionEngine / RecommendationEngine).

CREATE TABLE farms (
    id          BINARY(16)    NOT NULL PRIMARY KEY,
    owner_id    BINARY(16)    NOT NULL,
    name        VARCHAR(150)  NOT NULL,
    village     VARCHAR(150)  NULL,
    district    VARCHAR(150)  NULL,
    state       VARCHAR(100)  NULL,
    pincode     VARCHAR(10)   NULL,
    latitude    DECIMAL(9,6)  NULL,
    longitude   DECIMAL(9,6)  NULL,
    created_at  TIMESTAMP(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  TIMESTAMP(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_farms_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX idx_farms_owner_id ON farms (owner_id);

CREATE TABLE crop_profiles (
    id                          BINARY(16)    NOT NULL PRIMARY KEY,
    crop_key                    VARCHAR(50)   NOT NULL,
    display_name                VARCHAR(100)  NOT NULL,
    category                    VARCHAR(50)   NULL,
    preferred_temp_min_c        DECIMAL(5,2)  NULL,
    preferred_temp_max_c        DECIMAL(5,2)  NULL,
    preferred_humidity_min_pct  DECIMAL(5,2)  NULL,
    preferred_humidity_max_pct  DECIMAL(5,2)  NULL,
    temperature_sensitivity     VARCHAR(20)   NULL,
    humidity_sensitivity        VARCHAR(20)   NULL,
    damage_sensitivity          VARCHAR(20)   NULL,
    quality_life_min_days       INT           NULL,
    quality_life_max_days       INT           NULL,
    storage_guidance            TEXT          NULL,
    transport_guidance          TEXT          NULL,
    risk_threshold_watch        DECIMAL(4,3)  NULL,
    risk_threshold_act_soon     DECIMAL(4,3)  NULL,
    risk_threshold_act_now      DECIMAL(4,3)  NULL,
    is_active                   TINYINT(1)    NOT NULL DEFAULT 1,
    created_at                  TIMESTAMP(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at                  TIMESTAMP(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_crop_profiles_crop_key UNIQUE (crop_key),
    CONSTRAINT ck_crop_profiles_temp_sensitivity CHECK (temperature_sensitivity IN ('LOW','MEDIUM','HIGH') OR temperature_sensitivity IS NULL),
    CONSTRAINT ck_crop_profiles_humidity_sensitivity CHECK (humidity_sensitivity IN ('LOW','MEDIUM','HIGH') OR humidity_sensitivity IS NULL),
    CONSTRAINT ck_crop_profiles_damage_sensitivity CHECK (damage_sensitivity IN ('LOW','MEDIUM','HIGH') OR damage_sensitivity IS NULL)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
