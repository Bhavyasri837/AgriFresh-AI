-- V6: Alerts surfaced to users, and the append-only audit log.
-- No alert-generation or audit-writing logic exists yet - schema only.

CREATE TABLE alerts (
    id             BINARY(16)   NOT NULL PRIMARY KEY,
    user_id        BINARY(16)   NOT NULL,
    crop_batch_id  BINARY(16)   NULL,
    severity       VARCHAR(20)  NOT NULL,
    title          VARCHAR(200) NOT NULL,
    message        TEXT         NULL,
    is_read        TINYINT(1)   NOT NULL DEFAULT 0,
    created_at     TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at     TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_alerts_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_alerts_crop_batch FOREIGN KEY (crop_batch_id) REFERENCES crop_batches (id) ON DELETE CASCADE,
    CONSTRAINT ck_alerts_severity CHECK (severity IN ('INFO','WARNING','CRITICAL'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX idx_alerts_user_id ON alerts (user_id);
CREATE INDEX idx_alerts_crop_batch_id ON alerts (crop_batch_id);
CREATE INDEX idx_alerts_is_read ON alerts (is_read);

CREATE TABLE audit_logs (
    id           BINARY(16)   NOT NULL PRIMARY KEY,
    user_id      BINARY(16)   NULL,
    action       VARCHAR(100) NOT NULL,
    entity_type  VARCHAR(60)  NOT NULL,
    entity_id    VARCHAR(100) NULL,
    details      TEXT         NULL,
    occurred_at  TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_audit_logs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX idx_audit_logs_user_id ON audit_logs (user_id);
CREATE INDEX idx_audit_logs_entity ON audit_logs (entity_type, entity_id);
CREATE INDEX idx_audit_logs_occurred_at ON audit_logs (occurred_at);
