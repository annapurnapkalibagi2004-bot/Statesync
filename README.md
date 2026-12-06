# StateSync Web – Websites That Resume Themselves

A Java Full Stack web application built with **React + Bootstrap + IndexedDB + Service Workers** and **Spring Boot + Spring Security (JWT) + WebSocket + MySQL 8** that captures and reconstructs a user's exact working state across devices, browser refreshes, crashes, and offline disconnections.

---

## Key Capabilities

1. **Cross-Device Workflow Recovery**: Captures workspace ID, active route, selected component, scroll position (`scrollX`/`scrollY`), form values, unsaved drafts, tasks, notes, temporary calculations, and workflow stage (`PLANNING` → `DESIGN` → `IMPLEMENTATION` → `REVIEW` → `COMPLETED`) and restores them with *"Your previous session has been restored. Continue where you left off."*
2. **Offline Resilience & Auto-Sync**: Persists every change immediately to browser **IndexedDB**, queues mutations while offline, detects `online`/`offline` transitions, displays `Offline` / `Syncing...` / `Synced` statuses, and automatically flushes the queue upon reconnection.
3. **Intelligent Conflict Resolution**: Enforces optimistic version locking (`baseVersion` vs `serverVersion`). Concurrent multi-device modifications create `conflict_records` with field-level diffs and allow **Keep Latest Server**, **Use Incoming Device State**, **Manual Merge**, or **Restore Earlier Version**.

---

## Project Structure

```
StateSync-Web/
├── frontend/                   # React 18 + Vite + Bootstrap 5 + IndexedDB + Service Worker
│   ├── public/
│   │   ├── index.html          # HTML template
│   │   ├── manifest.json       # PWA manifest
│   │   └── sw.js               # Service Worker for offline shell caching
│   ├── src/
│   │   ├── assets/             # Custom CSS theme & responsive layout rules
│   │   ├── components/         # SyncStatusBadge, ProtectedRoute
│   │   ├── context/            # AuthContext, SyncContext (online/offline + STOMP WS)
│   │   ├── hooks/              # useAutoSave hook
│   │   ├── layouts/            # AppLayout (sidebar, topbar, alerts)
│   │   ├── offline/            # indexedDB.js, offlineQueue.js, syncManager.js
│   │   ├── pages/              # All 10 required responsive UI pages
│   │   ├── services/           # Axios API clients (auth, workspace, sync)
│   │   ├── state/              # stateCapture.js (UI, scroll, form, calc capture)
│   │   ├── utils/              # deviceInfo.js, dateUtils.js
│   │   ├── App.jsx             # Router & RouteTracker
│   │   └── main.jsx            # Bootstrap + Service Worker registration
│   ├── package.json
│   └── vite.config.js
│
├── backend/                    # Spring Boot 3.4 + Java 21+ + Maven + JWT + STOMP WS
│   ├── src/main/java/com/statesync/
│   │   ├── config/             # SecurityConfig, WebSocketConfig
│   │   ├── controller/         # Auth, Workspace, State, Sync, Conflict, Version, Dashboard
│   │   ├── dto/                # Request/response DTO classes
│   │   ├── entity/             # 9 JPA entities matching statesync_db tables
│   │   ├── exception/          # GlobalExceptionHandler & custom exceptions (403, 404, 409)
│   │   ├── repository/         # Spring Data JPA repositories
│   │   ├── security/           # JwtTokenProvider, JwtAuthenticationFilter, UserPrincipal
│   │   ├── service/            # Auth, Device, Workspace, StateSync, Conflict, VersionHistory, ActivityLog
│   │   ├── synchronization/    # StateDiffEngine
│   │   ├── websocket/          # SyncNotificationService
│   │   └── StateSyncApplication.java
│   ├── src/main/resources/application.properties
│   ├── src/test/               # StateSyncIntegrationTest (MockMvc end-to-end tests)
│   ├── pom.xml
│   └── README.md
│
├── database/                   # Separate MySQL 8 scripts & documentation
│   ├── schema.sql              # Creates statesync_db
│   ├── tables.sql              # Creates all 9 normalized tables + indexes + FKs
│   ├── sample_data.sql         # Sample users, devices, workspaces, states, versions
│   └── database_documentation.md
│
└── docs/
    ├── architecture.md
    ├── api_documentation.md
    └── project_workflow.md
```

---

## Sample Login Credentials (Local Testing)

After importing `database/sample_data.sql`:
- **Demo User 1**: `demo@statesync.dev` / Password: `Password123!`
- **Demo User 2** (for testing cross-user isolation): `alex@statesync.dev` / Password: `Password123!`

---

## Setup & Running Separately

### 1. Database Setup (MySQL 8)
```bash
mysql -u root -p < database/schema.sql
mysql -u root -p < database/tables.sql
mysql -u root -p < database/sample_data.sql
```

### 2. Backend Setup (Spring Boot)
Configure MySQL credentials via environment variables (or edit `backend/src/main/resources/application.properties`):
```bash
cd backend
# Windows PowerShell example:
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
mvn spring-boot:run
```
Backend runs on `http://localhost:8080`.

To run backend automated integration tests (uses isolated in-memory H2 MySQL-mode DB):
```bash
cd backend
mvn test
```

### 3. Frontend Setup (React + Vite)
```bash
cd frontend
npm install
npm run dev
```
Frontend runs on `http://localhost:5173` and proxies `/api` and `/ws` to `http://localhost:8080`.

---

## Testing Scenarios & Expected Results

| # | Scenario | Steps | Expected Result |
|---|---|---|---|
| 1 | Save workspace & refresh | Edit notes, calculator, tasks, scroll down, wait for `Synced` (or click **Save & Sync Now**), then refresh (`F5`) | Exact stage, tasks, notes, calculations, selected component, and scroll position reload cleanly. |
| 2 | Close browser & reopen | Make edits, close tab/browser completely, reopen `http://localhost:5173` | JWT + IndexedDB state persists; Dashboard shows **Continue Working** to resume immediately. |
| 3 | Cross-device restore | Log in on a second browser/incognito window (`Device B`) as `demo@statesync.dev`, go to **Cross-Device Recovery**, click **Continue Previous Session** | Workspace opens with banner: *"Your previous session has been restored. Continue where you left off."* |
| 4 | Offline editing | Open DevTools → Network → **Offline**, edit notes/tasks/calculator | Status badge changes to `Offline (1 queued)`, changes persist in IndexedDB. |
| 5 | Reconnect auto-sync | Switch DevTools back to **Online** | Status changes `Syncing...` → `Synced`, queued operations flush automatically to backend. |
| 6 | Multi-device concurrent edit | Keep Device A offline on `v2`, edit & sync on Device B (`v3`), then bring Device A online | Backend returns `409 Conflict` / creates `PENDING` conflict record; status badge shows `Conflict (1)`. |
| 7 | Conflict resolution | Open **Conflict Resolution**, compare diffs, click **Keep Latest Server**, **Use Incoming**, or **Save Manual Merge** | Conflict transitions to `RESOLVED`, workspace advances to `v4`, new snapshot saved. |
| 8 | Restore earlier version | Open **Version History**, select an older version (`v1` or `v2`), click **Restore** | Live state reverts to that snapshot and records a new restored version entry. |
| 9 | Cross-user isolation | Log in as `alex@statesync.dev` and attempt to navigate to or request User 1's workspace ID | Backend returns `403 Forbidden`; UI displays **Access Denied**. |
