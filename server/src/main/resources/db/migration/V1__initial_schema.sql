CREATE TABLE IF NOT EXISTS users (
    id VARCHAR(64) PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_salt VARCHAR(128) NOT NULL,
    password_hash VARCHAR(256) NOT NULL,
    created_at_epoch_ms BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS devices (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    device_name VARCHAR(128) NOT NULL,
    platform VARCHAR(32) NOT NULL,
    is_revoked BOOLEAN NOT NULL DEFAULT FALSE,
    last_seen_epoch_ms BIGINT NOT NULL,
    created_at_epoch_ms BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS refresh_tokens (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    device_id VARCHAR(64) NOT NULL REFERENCES devices(id) ON DELETE CASCADE,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    expires_at_epoch_ms BIGINT NOT NULL,
    is_revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at_epoch_ms BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS consent_records (
    user_id VARCHAR(64) PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    cloud_ai_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    redact_sensitive_amounts BOOLEAN NOT NULL DEFAULT TRUE,
    sync_consent_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    policy_version VARCHAR(32) NOT NULL DEFAULT '1.0',
    updated_at_epoch_ms BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS sync_entities (
    user_id VARCHAR(64) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    entity_type VARCHAR(32) NOT NULL,
    entity_id VARCHAR(128) NOT NULL,
    version BIGINT NOT NULL,
    payload_json TEXT NOT NULL,
    updated_by_device_id VARCHAR(64) NOT NULL,
    updated_at_epoch_ms BIGINT NOT NULL,
    PRIMARY KEY (user_id, entity_type, entity_id)
);

CREATE TABLE IF NOT EXISTS sync_operations (
    user_id VARCHAR(64) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    idempotency_key VARCHAR(160) NOT NULL,
    device_id VARCHAR(64) NOT NULL,
    entity_type VARCHAR(32) NOT NULL,
    entity_id VARCHAR(128) NOT NULL,
    operation_type VARCHAR(16) NOT NULL,
    entity_version BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at_epoch_ms BIGINT NOT NULL,
    PRIMARY KEY (user_id, idempotency_key)
);

CREATE TABLE IF NOT EXISTS sync_tombstones (
    user_id VARCHAR(64) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    entity_type VARCHAR(32) NOT NULL,
    entity_id VARCHAR(128) NOT NULL,
    deleted_at_epoch_ms BIGINT NOT NULL,
    PRIMARY KEY (user_id, entity_type, entity_id)
);

CREATE TABLE IF NOT EXISTS sync_conflicts (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    entity_type VARCHAR(32) NOT NULL,
    entity_id VARCHAR(128) NOT NULL,
    local_version BIGINT NOT NULL,
    remote_version BIGINT NOT NULL,
    remote_summary VARCHAR(256) NOT NULL,
    resolution_status VARCHAR(32) NOT NULL DEFAULT 'OPEN',
    created_at_epoch_ms BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS backup_metadata (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    schema_version BIGINT NOT NULL,
    payload_sha256_hex VARCHAR(128) NOT NULL,
    created_at_epoch_ms BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS ai_audit_metadata (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(32) NOT NULL,
    created_at_epoch_ms BIGINT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_sync_entities_updated ON sync_entities(user_id, updated_at_epoch_ms);
CREATE INDEX IF NOT EXISTS idx_sync_tombstones_deleted ON sync_tombstones(user_id, deleted_at_epoch_ms);
