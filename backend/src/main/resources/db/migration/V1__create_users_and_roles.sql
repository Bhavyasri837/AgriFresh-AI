-- V1: Core identity tables. Authentication logic is implemented in Phase 2;
-- this migration only establishes the schema (password_hash is nullable for now).

CREATE TABLE roles (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(50)  NOT NULL,
    created_at  TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_roles_name UNIQUE (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE users (
    id                  BINARY(16)   NOT NULL PRIMARY KEY,
    full_name           VARCHAR(150) NOT NULL,
    phone_number        VARCHAR(20)  NOT NULL,
    email               VARCHAR(150) NULL,
    password_hash       VARCHAR(255) NULL,
    preferred_language  VARCHAR(10)  NOT NULL DEFAULT 'en',
    is_active           TINYINT(1)   NOT NULL DEFAULT 1,
    created_at          TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_users_phone_number UNIQUE (phone_number)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE user_roles (
    user_id  BINARY(16) NOT NULL,
    role_id  BIGINT     NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Fixed application roles. Row data, not a Java enum, so new roles can be added without a code change.
INSERT INTO roles (name) VALUES
    ('FARMER'),
    ('ADMIN'),
    ('AGRICULTURAL_OFFICER'),
    ('FPO_MANAGER');
