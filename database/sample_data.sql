-- ============================================================================
-- StateSync Web - Sample Seed Data
-- Database: statesync_db (MySQL 8.0+)
-- Demo Credentials:
--   1) Email: demo@statesync.dev     | Password: Password123!
--   2) Email: alex@statesync.dev     | Password: Password123!
-- (BCrypt hashes below correspond to "Password123!" with strength 10)
-- ============================================================================

USE statesync_db;

INSERT INTO users (id, username, email, password_hash, full_name, role, auto_sync_enabled, sync_interval_seconds, preferred_conflict_strategy)
VALUES
    (1, 'demo_user', 'demo@statesync.dev', '$2a$10$hBqG7.9QO3U7Fwr.2Ynvy.03ecRNfFwesG0vy9LpG0qPuA/bKUCuK', 'Rishi Sharma', 'USER', TRUE, 5, 'PROMPT'),
    (2, 'alex_dev', 'alex@statesync.dev', '$2a$10$hBqG7.9QO3U7Fwr.2Ynvy.03ecRNfFwesG0vy9LpG0qPuA/bKUCuK', 'Alex Rivera', 'USER', TRUE, 5, 'PROMPT')
ON DUPLICATE KEY UPDATE updated_at = CURRENT_TIMESTAMP;

INSERT INTO devices (id, user_id, device_identifier, device_name, device_type, browser_info, os_info, last_seen_at, is_active)
VALUES
    (1, 1, 'dev-laptop-chrome-01', 'Work Laptop (Chrome)', 'DESKTOP', 'Chrome 132', 'Windows 11', NOW() - INTERVAL 15 MINUTE, TRUE),
    (2, 1, 'dev-tablet-edge-02', 'Surface Tablet (Edge)', 'TABLET', 'Edge 132', 'Windows 11', NOW() - INTERVAL 2 HOUR, TRUE),
    (3, 2, 'dev-macbook-safari-01', 'MacBook Pro (Safari)', 'DESKTOP', 'Safari 18', 'macOS 15', NOW() - INTERVAL 1 DAY, TRUE)
ON DUPLICATE KEY UPDATE last_seen_at = VALUES(last_seen_at);

INSERT INTO workspaces (id, user_id, title, description, category, workflow_stage, status, layout_config, is_archived, current_version, last_synced_at)
VALUES
    (1, 1, 'Q4 Cloud Migration Blueprint', 'Cross-device architecture planning, cost estimation, and task tracker.', 'Engineering', 'IMPLEMENTATION', 'ACTIVE', '{"columns":2,"theme":"light","compact":false}', FALSE, 2, NOW() - INTERVAL 15 MINUTE),
    (2, 1, 'Product Launch Campaign', 'Marketing deliverables, budget calculator, and review checklist.', 'Marketing', 'REVIEW', 'ACTIVE', '{"columns":3,"theme":"light","compact":true}', FALSE, 1, NOW() - INTERVAL 3 HOUR),
    (3, 2, 'Alex Private Security Audit', 'Isolated workspace owned by Alex for authorization verification.', 'Security', 'PLANNING', 'ACTIVE', '{"columns":2,"theme":"light","compact":false}', FALSE, 1, NOW() - INTERVAL 1 DAY)
ON DUPLICATE KEY UPDATE updated_at = CURRENT_TIMESTAMP;

INSERT INTO workspace_states (
    id, workspace_id, user_id, device_id, current_route, selected_component,
    scroll_x, scroll_y, form_values_json, unsaved_changes_json, components_json,
    tasks_json, notes_content, temp_calculations_json, workflow_stage, is_dirty, state_version, last_active_at
)
VALUES
    (
        1, 1, 1, 1, '/workspaces/1/edit', 'calc-panel',
        0, 240,
        '{"projectLead":"Rishi Sharma","targetRegion":"ap-south-1","budgetCap":"18500","notesDraft":"Verify RDS failover"}',
        '{"hasDraft":true,"modifiedFields":["budgetCap","notesDraft"]}',
        '[{"id":"comp-1","type":"TASK_BOARD","title":"Migration Milestones","x":0,"y":0,"w":6},{"id":"calc-panel","type":"CALCULATOR","title":"Cloud Cost Estimator","x":6,"y":0,"w":6},{"id":"comp-3","type":"NOTES","title":"Architecture Notes","x":0,"y":1,"w":12}]',
        '[{"id":"t1","title":"Configure MySQL 8 Read Replica","done":true,"priority":"HIGH"},{"id":"t2","title":"Enable JWT Refresh Rotation","done":false,"priority":"HIGH"},{"id":"t3","title":"Load Test WebSocket Sync","done":false,"priority":"MEDIUM"}]',
        'Primary DB runs on MySQL 8.0. Remember to keep IndexedDB queue flush order FIFO on reconnect.',
        '{"computeMonthly":4200,"storageMonthly":850,"bandwidthMonthly":340,"discountPercent":10,"estimatedTotal":4851}',
        'IMPLEMENTATION', FALSE, 2, NOW() - INTERVAL 15 MINUTE
    ),
    (
        2, 2, 1, 2, '/workspaces/2/edit', 'comp-launch-tasks',
        0, 110,
        '{"campaignName":"StateSync 2.0 Launch","launchDate":"2026-12-20","channel":"Product Hunt"}',
        '{"hasDraft":false,"modifiedFields":[]}',
        '[{"id":"comp-launch-tasks","type":"TASK_BOARD","title":"Launch Checklist","x":0,"y":0,"w":6},{"id":"comp-launch-notes","type":"NOTES","title":"Press Kit Notes","x":6,"y":0,"w":6}]',
        '[{"id":"lt1","title":"Finalize demo video","done":true,"priority":"HIGH"},{"id":"lt2","title":"Publish API docs","done":false,"priority":"MEDIUM"}]',
        'Highlight zero-data-loss offline editing and instant cross-device resume.',
        '{"adSpend":1500,"creatorBudget":900,"contingency":300,"estimatedTotal":2700}',
        'REVIEW', FALSE, 1, NOW() - INTERVAL 3 HOUR
    ),
    (
        3, 2, 2, 3, '/workspaces/3/edit', 'comp-sec-1',
        0, 0,
        '{"auditor":"Alex Rivera","scope":"RBAC & JWT"}',
        '{"hasDraft":false,"modifiedFields":[]}',
        '[{"id":"comp-sec-1","type":"TASK_BOARD","title":"Audit Checklist","x":0,"y":0,"w":12}]',
        '[{"id":"s1","title":"Verify cross-user isolation","done":true,"priority":"HIGH"}]',
        'Workspace belongs strictly to user 2.',
        '{"findings":0,"estimatedTotal":0}',
        'PLANNING', FALSE, 1, NOW() - INTERVAL 1 DAY
    )
ON DUPLICATE KEY UPDATE updated_at = CURRENT_TIMESTAMP;

INSERT INTO state_versions (id, workspace_id, user_id, device_id, version_number, snapshot_json, change_summary, workflow_stage, is_restored_version, created_at)
VALUES
    (
        1, 1, 1, 1, 1,
        '{"workspaceId":1,"workflowStage":"PLANNING","selectedComponent":"comp-1","scrollY":0,"formValues":{"projectLead":"Rishi Sharma","targetRegion":"ap-south-1","budgetCap":"15000"},"tasks":[{"id":"t1","title":"Configure MySQL 8 Read Replica","done":false,"priority":"HIGH"}],"notesContent":"Initial migration outline.","tempCalculations":{"computeMonthly":3800,"storageMonthly":700,"bandwidthMonthly":300,"discountPercent":5,"estimatedTotal":4560}}',
        'Initial workspace blueprint created', 'PLANNING', FALSE, NOW() - INTERVAL 4 HOUR
    ),
    (
        2, 1, 1, 1, 2,
        '{"workspaceId":1,"workflowStage":"IMPLEMENTATION","selectedComponent":"calc-panel","scrollY":240,"formValues":{"projectLead":"Rishi Sharma","targetRegion":"ap-south-1","budgetCap":"18500","notesDraft":"Verify RDS failover"},"tasks":[{"id":"t1","title":"Configure MySQL 8 Read Replica","done":true,"priority":"HIGH"},{"id":"t2","title":"Enable JWT Refresh Rotation","done":false,"priority":"HIGH"},{"id":"t3","title":"Load Test WebSocket Sync","done":false,"priority":"MEDIUM"}],"notesContent":"Primary DB runs on MySQL 8.0. Remember to keep IndexedDB queue flush order FIFO on reconnect.","tempCalculations":{"computeMonthly":4200,"storageMonthly":850,"bandwidthMonthly":340,"discountPercent":10,"estimatedTotal":4851}}',
        'Updated budget calculator and moved to IMPLEMENTATION stage', 'IMPLEMENTATION', FALSE, NOW() - INTERVAL 15 MINUTE
    ),
    (
        3, 2, 1, 2, 1,
        '{"workspaceId":2,"workflowStage":"REVIEW","selectedComponent":"comp-launch-tasks","scrollY":110,"formValues":{"campaignName":"StateSync 2.0 Launch","launchDate":"2026-12-20","channel":"Product Hunt"},"tasks":[{"id":"lt1","title":"Finalize demo video","done":true,"priority":"HIGH"},{"id":"lt2","title":"Publish API docs","done":false,"priority":"MEDIUM"}],"notesContent":"Highlight zero-data-loss offline editing and instant cross-device resume.","tempCalculations":{"adSpend":1500,"creatorBudget":900,"contingency":300,"estimatedTotal":2700}}',
        'Initial campaign setup', 'REVIEW', FALSE, NOW() - INTERVAL 3 HOUR
    )
ON DUPLICATE KEY UPDATE change_summary = VALUES(change_summary);

INSERT INTO sync_history (workspace_id, user_id, device_id, sync_type, sync_status, client_version, server_version, items_synced, details, synced_at)
VALUES
    (1, 1, 1, 'INITIAL_SAVE', 'SYNCED', 1, 1, 1, 'Workspace state v1 saved from Work Laptop (Chrome)', NOW() - INTERVAL 4 HOUR),
    (1, 1, 1, 'AUTO_SYNC', 'SYNCED', 1, 2, 1, 'Captured scroll position, cost calculation, and workflow stage transition', NOW() - INTERVAL 15 MINUTE),
    (2, 1, 2, 'OFFLINE_QUEUE_SYNC', 'SYNCED', 0, 1, 2, 'Synchronized 2 queued offline updates after reconnect', NOW() - INTERVAL 3 HOUR);

INSERT INTO user_sessions (id, user_id, device_id, workspace_id, session_token_id, last_route, session_status, started_at, last_heartbeat_at, ended_at)
VALUES
    (1, 1, 1, 1, 'seed-session-laptop-01', '/workspaces/1/edit', 'SUSPENDED', NOW() - INTERVAL 45 MINUTE, NOW() - INTERVAL 15 MINUTE, NULL),
    (2, 1, 2, 2, 'seed-session-tablet-02', '/workspaces/2/edit', 'ENDED', NOW() - INTERVAL 4 HOUR, NOW() - INTERVAL 3 HOUR, NOW() - INTERVAL 3 HOUR)
ON DUPLICATE KEY UPDATE last_heartbeat_at = VALUES(last_heartbeat_at);

INSERT INTO activity_logs (user_id, workspace_id, device_id, action_type, description, metadata_json, created_at)
VALUES
    (1, 1, 1, 'WORKSPACE_CREATED', 'Created workspace "Q4 Cloud Migration Blueprint"', '{"version":1}', NOW() - INTERVAL 4 HOUR),
    (1, 1, 1, 'STATE_SYNCED', 'Auto-saved workspace state v2 on Work Laptop (Chrome)', '{"workflowStage":"IMPLEMENTATION","scrollY":240}', NOW() - INTERVAL 15 MINUTE),
    (1, 2, 2, 'OFFLINE_SYNC_COMPLETED', 'Flushed 2 offline queued operations from Surface Tablet (Edge)', '{"itemsSynced":2}', NOW() - INTERVAL 3 HOUR);
