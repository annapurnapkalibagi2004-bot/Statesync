# StateSync Web — REST API & WebSocket Documentation

Base URL: `http://localhost:8080/api`
Authentication Header: `Authorization: Bearer <jwt_token>`
Optional Device/Session Headers: `X-Device-Id`, `X-Session-Token`

## 1. Authentication & Sessions
| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/auth/register` | Register a new user, register device, create session, return JWT |
| `POST` | `/api/auth/login` | Authenticate user, touch/register device, create session, return JWT |
| `POST` | `/api/auth/logout` | Mark current session `ENDED` |
| `GET` | `/api/auth/profile` | Retrieve authenticated user profile & sync preferences |
| `PUT` | `/api/auth/profile` | Update full name, auto-sync, sync interval, and conflict strategy |
| `GET` | `/api/auth/devices` | List all registered devices for the authenticated user |
| `GET` | `/api/auth/sessions` | List active and historical sessions across devices |
| `POST` | `/api/auth/sessions/heartbeat` | Update active workspace & route heartbeat for current session |

## 2. Workspaces
| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/workspaces` | Create workspace + initialize default `WorkspaceState` & `StateVersion` v1 |
| `GET` | `/api/workspaces` | List user's active workspaces |
| `GET` | `/api/workspaces/{id}` | Get workspace details (403 if owned by another user) |
| `PUT` | `/api/workspaces/{id}` | Update workspace metadata/stage/layout |
| `DELETE` | `/api/workspaces/{id}` | Delete workspace and cascading state/versions |

## 3. State Capture & Restoration
| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/states/save` | Save/sync captured UI & workflow state; returns `409 Conflict` if `baseVersion < serverVersion` |
| `GET` | `/api/states/{workspaceId}` | Fetch latest live workspace state |
| `PUT` | `/api/states/{workspaceId}` | Update workspace state |
| `GET` | `/api/states/{workspaceId}/restore` | Restore session with `"Your previous session has been restored. Continue where you left off."` |

## 4. Synchronization
| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/sync` | Trigger manual state sync |
| `GET` | `/api/sync/status` | Get sync status (`SYNCED` / `CONFLICT_PENDING`), pending conflicts, dirty workspaces |
| `POST` | `/api/sync/offline-queue` | Flush ordered batch of offline queued state operations |
| `GET` | `/api/sync/history` | List recent synchronization events |

## 5. Conflict Management
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/conflicts` | List all pending and resolved conflicts for the user |
| `POST` | `/api/conflicts/resolve` | Resolve conflict using `KEEP_SERVER`, `USE_CLIENT`, `MANUAL_MERGE`, or `RESTORE_VERSION` |

## 6. Version History & Dashboard
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/versions/{workspaceId}` | List all immutable version snapshots for a workspace |
| `GET` | `/api/versions/{workspaceId}/{versionId}` | Get a specific snapshot |
| `POST` | `/api/versions/restore` | Restore an earlier version as the new authoritative live state |
| `GET` | `/api/dashboard/summary` | Fetch dashboard KPIs, recent workspaces, devices, and recoverable session |
| `GET` | `/api/activity` | List user activity logs |

## 7. WebSocket Topic
- Endpoint: `/ws` (SockJS/STOMP) and `/ws-native`
- Subscription topic: `/topic/sync/{userId}`
- Emitted event types: `STATE_SYNCED`, `SESSION_RESTORED`, `CONFLICT_DETECTED`, `CONFLICT_RESOLVED`, `VERSION_RESTORED`
