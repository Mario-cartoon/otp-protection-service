CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    login VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    is_admin BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_users_single_admin
    ON users (is_admin)
    WHERE is_admin = TRUE;

CREATE TABLE IF NOT EXISTS otp_config (
    id SMALLINT PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    code_length INTEGER NOT NULL CHECK (code_length BETWEEN 4 AND 12),
    ttl_seconds INTEGER NOT NULL CHECK (ttl_seconds BETWEEN 30 AND 86400),
    cleanup_interval_seconds INTEGER NOT NULL CHECK (cleanup_interval_seconds BETWEEN 5 AND 86400),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

INSERT INTO otp_config (id, code_length, ttl_seconds, cleanup_interval_seconds)
VALUES (1, 6, 300, 60)
ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS otp_codes (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    operation_id VARCHAR(120) NOT NULL,
    channel VARCHAR(20) NOT NULL CHECK (channel IN ('FILE', 'SMS', 'EMAIL')),
    code_hash VARCHAR(255) NOT NULL,
    code_salt VARCHAR(50) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE', 'EXPIRED', 'USED')),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMP NOT NULL,
    validated_at TIMESTAMP NULL
);

CREATE INDEX IF NOT EXISTS ix_otp_codes_user_id ON otp_codes(user_id);
CREATE INDEX IF NOT EXISTS ix_otp_codes_status_expires ON otp_codes(status, expires_at);
