-- ============================================================================
-- StateSync Web - Table Definitions
-- Database: statesync_db (MySQL 8.0+)
-- ============================================================================

USE statesync_db;

-- Disable foreign key checks temporarily for clean re-creation if needed
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS activity_logs;
DROP TABLE IF EXISTS user_sessions;
DROP TABLE IF EXISTS conflict_records;
DROP TABLE IF EXISTS sync_history;
DROP TABLE IF EXISTS state_versions;
DROP TABLE IF EXISTS workspace_states;
DROP TABLE IF EXISTS workspaces;
DROP TABLE IF EXISTS devices;
DROP TABLE IF EXISTS users;

SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------------------------------------------------------
-- 1. users
-- Stores registered user accounts and cross-device synchronization preferences.
-- ----------------------------------------------------------------------------
CREATE TABLE users (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    username VARCHAR(60) NOT NULL,
    email VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    role VARCHAR(30) NOT NULL DEFAULT 'USER',
    auto_sync_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    sync_interval_seconds INT NOT NULL DEFAULT 5,
    preferred_conflict_strategy VARCHAR(30) NOT NULL DEFAULT 'PROMPT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_username (username),
    UNIQUE KEY uk_users_email (email),
    INDEX idx_users_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 2. devices
-- Tracks individual browsers/devices authenticated for a user.
-- ----------------------------------------------------------------------------
CREATE TABLE devices (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    device_identifier VARCHAR(128) NOT NULL,
    device_name VARCHAR(120) NOT NULL,
    device_type VARCHAR(40) NOT NULL DEFAULT 'DESKTOP',
    browser_info VARCHAR(150) NULL,
    os_info VARCHAR(150) NULL,
    last_seen_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_devices_user_identifier (user_id, device_identifier),
    INDEX idx_devices_user_active (user_id, is_active),
    CONSTRAINT fk_devices_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 3. workspaces
-- Core user workspaces with workflow stage, layout metadata, and version lock.
-- ----------------------------------------------------------------------------
CREATE TABLE workspaces (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    title VARCHAR(160) NOT NULL,
    description TEXT NULL,
    category VARCHAR(60) NOT NULL DEFAULT 'General',
    workflow_stage VARCHAR(60) NOT NULL DEFAULT 'PLANNING',
    status VARCHAR(40) NOT NULL DEFAULT 'ACTIVE',
    layout_config JSON NULL,
    is_archived BOOLEAN NOT NULL DEFAULT FALSE,
    current_version BIGINT UNSIGNED NOT NULL DEFAULT 1,
    last_synced_at TIMESTAMP NULL DEFAULT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_workspaces_user_updated (user_id, updated_at DESC),
    INDEX idx_workspaces_user_status (user_id, status),
    CONSTRAINT fk_workspaces_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 4. workspace_states
-- Latest live captured state per workspace (UI position, forms, calculations,
-- tasks, notes, unsaved changes, and version for optimistic locking).
-- ----------------------------------------------------------------------------
CREATE TABLE workspace_states (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    workspace_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    device_id BIGINT UNSIGNED NULL,
    current_route VARCHAR(255) NOT NULL DEFAULT '/workspaces',
    selected_component VARCHAR(120) NULL,
    scroll_x INT NOT NULL DEFAULT 0,
    scroll_y INT NOT NULL DEFAULT 0,
    form_values_json JSON NULL,
    unsaved_changes_json JSON NULL,
    components_json JSON NULL,
    tasks_json JSON NULL,
    notes_content LONGTEXT NULL,
    temp_calculations_json JSON NULL,
    workflow_stage VARCHAR(60) NOT NULL DEFAULT 'PLANNING',
    is_dirty BOOLEAN NOT NULL DEFAULT FALSE,
    state_version BIGINT UNSIGNED NOT NULL DEFAULT 1,
    last_active_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_workspace_states_workspace (workspace_id),
    INDEX idx_workspace_states_user (user_id, last_active_at DESC),
    CONSTRAINT fk_ws_states_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces (id) ON DELETE CASCADE,
    CONSTRAINT fk_ws_states_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_ws_states_device FOREIGN KEY (device_id) REFERENCES devices (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 5. state_versions
-- Immutable version snapshots for rollback, audit, and conflict comparison.
-- ----------------------------------------------------------------------------
CREATE TABLE state_versions (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    workspace_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    device_id BIGINT UNSIGNED NULL,
    version_number BIGINT UNSIGNED NOT NULL,
    snapshot_json JSON NOT NULL,
    change_summary VARCHAR(255) NULL,
    workflow_stage VARCHAR(60) NOT NULL DEFAULT 'PLANNING',
    is_restored_version BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_state_versions_ws_ver (workspace_id, version_number),
    INDEX idx_state_versions_ws_created (workspace_id, created_at DESC),
    INDEX idx_state_versions_user (user_id),
    CONSTRAINT fk_state_versions_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces (id) ON DELETE CASCADE,
    CONSTRAINT fk_state_versions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_state_versions_device FOREIGN KEY (device_id) REFERENCES devices (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 6. sync_history
-- Audit trail of online, offline-queue, and cross-device synchronizations.
-- ----------------------------------------------------------------------------
CREATE TABLE sync_history (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    workspace_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    device_id BIGINT UNSIGNED NULL,
    sync_type VARCHAR(40) NOT NULL DEFAULT 'AUTO_SYNC',
    sync_status VARCHAR(30) NOT NULL DEFAULT 'SYNCED',
    client_version BIGINT UNSIGNED NOT NULL,
    server_version BIGINT UNSIGNED NOT NULL,
    items_synced INT NOT NULL DEFAULT 1,
    details VARCHAR(500) NULL,
    synced_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_sync_history_user_time (user_id, synced_at DESC),
    INDEX idx_sync_history_ws_time (workspace_id, synced_at DESC),
    CONSTRAINT fk_sync_history_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces (id) ON DELETE CASCADE,
    CONSTRAINT fk_sync_history_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_sync_history_device FOREIGN KEY (device_id) REFERENCES devices (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 7. conflict_records
-- Stores detected multi-device editing conflicts and their resolution outcome.
-- ----------------------------------------------------------------------------
CREATE TABLE conflict_records (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    workspace_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    source_device_id BIGINT UNSIGNED NULL,
    target_device_id BIGINT UNSIGNED NULL,
    client_version BIGINT UNSIGNED NOT NULL,
    server_version BIGINT UNSIGNED NOT NULL,
    client_state_json JSON NOT NULL,
    server_state_json JSON NOT NULL,
    diff_summary_json JSON NULL,
    resolution_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    resolution_choice VARCHAR(40) NULL,
    resolved_state_json JSON NULL,
    resolved_by_user_id BIGINT UNSIGNED NULL,
    detected_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMP NULL DEFAULT NULL,
    PRIMARY KEY (id),
    INDEX idx_conflicts_user_status (user_id, resolution_status),
    INDEX idx_conflicts_ws_detected (workspace_id, detected_at DESC),
    CONSTRAINT fk_conflicts_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces (id) ON DELETE CASCADE,
    CONSTRAINT fk_conflicts_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_conflicts_source_device FOREIGN KEY (source_device_id) REFERENCES devices (id) ON DELETE SET NULL,
    CONSTRAINT fk_conflicts_target_device FOREIGN KEY (target_device_id) REFERENCES devices (id) ON DELETE SET NULL,
    CONSTRAINT fk_conflicts_resolved_by FOREIGN KEY (resolved_by_user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 8. user_sessions
-- Tracks active and historical browser/device sessions for cross-device resume.
-- ----------------------------------------------------------------------------
CREATE TABLE user_sessions (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    device_id BIGINT UNSIGNED NULL,
    workspace_id BIGINT UNSIGNED NULL,
    session_token_id VARCHAR(128) NOT NULL,
    last_route VARCHAR(255) NOT NULL DEFAULT '/dashboard',
    session_status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_heartbeat_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_at TIMESTAMP NULL DEFAULT NULL,
    restored_from_session_id BIGINT UNSIGNED NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_sessions_token (session_token_id),
    INDEX idx_user_sessions_user_status (user_id, session_status, last_heartbeat_at DESC),
    CONSTRAINT fk_user_sessions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_sessions_device FOREIGN KEY (device_id) REFERENCES devices (id) ON DELETE SET NULL,
    CONSTRAINT fk_user_sessions_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 9. activity_logs
-- Comprehensive user, sync, recovery, and conflict audit log.
-- ----------------------------------------------------------------------------
CREATE TABLE activity_logs (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    workspace_id BIGINT UNSIGNED NULL,
    device_id BIGINT UNSIGNED NULL,
    action_type VARCHAR(60) NOT NULL,
    description VARCHAR(500) NOT NULL,
    metadata_json JSON NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_activity_logs_user_created (user_id, created_at DESC),
    INDEX idx_activity_logs_ws_created (workspace_id, created_at DESC),
    CONSTRAINT fk_activity_logs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_activity_logs_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces (id) ON DELETE SET NULL,
    CONSTRAINT fk_activity_logs_device FOREIGN KEY (device_id) REFERENCES devices (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
