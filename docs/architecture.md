# StateSync Web — System Architecture

## 1. Architectural Separation
StateSync Web strictly decouples the presentation layer, API/business logic layer, and persistence layer:

1. **Frontend (`frontend/`)**: React 18 SPA styled with Bootstrap 5 + Bootstrap Icons, communicating with the backend via Axios REST requests and STOMP-over-SockJS WebSockets. Uses browser **IndexedDB** (`statesync_local_db`) for instant state snapshots & offline mutation queueing, plus a **Service Worker** (`public/sw.js`) for offline shell resilience.
2. **Backend (`backend/`)**: Java Spring Boot 3.4 REST API & WebSocket broker with stateless JWT authentication (`JwtAuthenticationFilter`), Spring Data JPA / Hibernate ORM, optimistic version-based synchronization (`StateSyncService`), field-level diff calculation (`StateDiffEngine`), and conflict resolution (`ConflictService`).
3. **Database (`database/`)**: Normalized MySQL 8.0 schema (`statesync_db`) across 9 tables (`users`, `devices`, `workspaces`, `workspace_states`, `state_versions`, `sync_history`, `conflict_records`, `user_sessions`, `activity_logs`).

## 2. State Capture & Recovery Pipeline
```
User Action (UI / Form / Scroll / Task / Calc / Stage)
   │
   ▼ (Immediate)
IndexedDB (`workspace_states` + `app_meta`)  ──► Browser Refresh / Crash Recovery
   │
   ├── Online? ──► Debounced POST /api/states/save (baseVersion check)
   │                   ├── baseVersion == serverVersion ──► Version++ & STOMP Broadcast
   │                   └── baseVersion < serverVersion  ──► HTTP 409 + ConflictRecord
   │
   └── Offline? ─► IndexedDB `offline_queue` (preserves original baseVersion)
                       └── On `window.online` ──► POST /api/sync/offline-queue
```

## 3. Security & Tenant Isolation
- All API routes except `/api/auth/register`, `/api/auth/login`, `/api/health`, and `/ws/**` require a valid Bearer JWT.
- Every workspace, state, version, conflict, and session service method enforces `workspace.getUser().getId().equals(authenticatedUserId)` and throws `UnauthorizedAccessException` (HTTP `403 Forbidden`) on cross-user access attempts.
