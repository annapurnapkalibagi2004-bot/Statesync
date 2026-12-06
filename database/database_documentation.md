# StateSync Web — Database Documentation (`statesync_db`)

## Overview
`statesync_db` is a normalized MySQL 8.0 relational database designed to persist users, devices, workspaces, live UI/workflow states, immutable state snapshots, synchronization history, conflict resolution records, active sessions, and audit logs.

## Entity Relationship Summary

| Table | Purpose | Key Relationships |
|---|---|---|
| `users` | User credentials and sync/conflict preferences | Parent of all user-owned entities |
| `devices` | Registered browsers/devices per user | `devices.user_id -> users.id` |
| `workspaces` | Workspace metadata, workflow stage, optimistic version lock | `workspaces.user_id -> users.id` |
| `workspace_states` | Latest live captured workflow & UI state (1:1 with workspace) | `workspace_id -> workspaces.id`, `device_id -> devices.id` |
| `state_versions` | Immutable JSON snapshots for rollback and diffing | `workspace_id -> workspaces.id`, `device_id -> devices.id` |
| `sync_history` | Chronological log of auto-syncs and offline queue flushes | `workspace_id -> workspaces.id`, `device_id -> devices.id` |
| `conflict_records` | Concurrent modification records, diff summaries, and resolutions | `workspace_id -> workspaces.id`, `source_device_id`, `target_device_id` |
| `user_sessions` | Active/suspended/ended sessions for cross-device resume | `user_id -> users.id`, `device_id -> devices.id`, `workspace_id -> workspaces.id` |
| `activity_logs` | Audit trail for workspace creation, sync, restore, and conflicts | `user_id -> users.id`, `workspace_id -> workspaces.id` |

## Optimistic Locking & Version Control
- Both `workspaces.current_version` and `workspace_states.state_version` track the authoritative server version.
- When a client submits a state update with `baseVersion < serverVersion`, the backend detects a version mismatch, records a `PENDING` row in `conflict_records` containing both `client_state_json` and `server_state_json` plus a structured `diff_summary_json`, and returns HTTP `409 Conflict` with conflict details so the user can choose **Keep Latest (Server)**, **Use Incoming (Client)**, **Restore Earlier Version**, or **Manual Merge**.

## Setup Commands
```bash
mysql -u root -p < database/schema.sql
mysql -u root -p < database/tables.sql
mysql -u root -p < database/sample_data.sql
```
