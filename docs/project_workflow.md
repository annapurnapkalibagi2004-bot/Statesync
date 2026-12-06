# StateSync Web — Synchronization & Recovery Workflow

## End-to-End Multi-Device Scenario

1. **Device A Login & Editing**: User logs in on Device A (`dev-a`). `AuthService` creates a `UserSession` and registers Device A in `devices`.
2. **Continuous State Capture**: As the user switches workflow stages, selects components, adds tasks, edits notes, updates calculator inputs, or scrolls, `stateCapture.js` immediately writes a snapshot into IndexedDB (`workspace_states`), and `useAutoSave` debounces a `POST /api/states/save` call.
3. **Device A Goes Offline**: When `window` fires `offline` (or Axios encounters a network error), `syncManager.js` switches the UI badge to `Offline`, continues saving full drafts to IndexedDB, and enqueues mutations into `offline_queue` while preserving the original `baseVersion`.
4. **Device B Login & Session Recovery**: User opens StateSync on Device B (`dev-b`). The Dashboard displays the active/suspended session banner, and clicking **Continue Working** or **Continue Previous Session** invokes `GET /api/states/{workspaceId}/restore` to reconstruct the exact stage, selected component, scroll offset, form inputs, and calculations.
5. **Concurrent Modification & Conflict Detection**: If Device B saves new edits (advancing the server to `v3`) while Device A was offline on `baseVersion = 2`, when Device A regains connectivity, `SyncContext` automatically invokes `flushOfflineQueue()` (`POST /api/sync/offline-queue`).
6. **Conflict Resolution**: The backend detects `baseVersion (2) < serverVersion (3)`, creates a `PENDING` row in `conflict_records` with a field-by-field `diff_summary_json`, and notifies the user via WebSocket + UI banner.
7. **Resolution & Version History**: On the **Conflict Resolution** page, the user inspects the diff and chooses **Keep Latest Server**, **Use Incoming Device State**, or **Manual Merge**, advancing the workspace to `v4` and preserving all previous snapshots in `state_versions` for future rollback.
