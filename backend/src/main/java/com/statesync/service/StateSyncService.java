package com.statesync.service;

import com.statesync.dto.HistoryDtos;
import com.statesync.dto.StateDtos;
import com.statesync.dto.WorkspaceDtos;
import com.statesync.entity.*;
import com.statesync.exception.ConflictDetectedException;
import com.statesync.repository.*;
import com.statesync.synchronization.StateDiffEngine;
import com.statesync.websocket.SyncNotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class StateSyncService {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceStateRepository workspaceStateRepository;
    private final StateVersionRepository stateVersionRepository;
    private final SyncHistoryRepository syncHistoryRepository;
    private final ConflictRecordRepository conflictRecordRepository;
    private final UserSessionRepository userSessionRepository;
    private final WorkspaceService workspaceService;
    private final AuthService authService;
    private final DeviceService deviceService;
    private final ActivityLogService activityLogService;
    private final StateDiffEngine stateDiffEngine;
    private final SyncNotificationService syncNotificationService;

    public StateSyncService(WorkspaceRepository workspaceRepository,
                            WorkspaceStateRepository workspaceStateRepository,
                            StateVersionRepository stateVersionRepository,
                            SyncHistoryRepository syncHistoryRepository,
                            ConflictRecordRepository conflictRecordRepository,
                            UserSessionRepository userSessionRepository,
                            WorkspaceService workspaceService,
                            AuthService authService,
                            DeviceService deviceService,
                            ActivityLogService activityLogService,
                            StateDiffEngine stateDiffEngine,
                            SyncNotificationService syncNotificationService) {
        this.workspaceRepository = workspaceRepository;
        this.workspaceStateRepository = workspaceStateRepository;
        this.stateVersionRepository = stateVersionRepository;
        this.syncHistoryRepository = syncHistoryRepository;
        this.conflictRecordRepository = conflictRecordRepository;
        this.userSessionRepository = userSessionRepository;
        this.workspaceService = workspaceService;
        this.authService = authService;
        this.deviceService = deviceService;
        this.activityLogService = activityLogService;
        this.stateDiffEngine = stateDiffEngine;
        this.syncNotificationService = syncNotificationService;
    }

    @Transactional(noRollbackFor = ConflictDetectedException.class)
    public StateDtos.StateResponseDto saveOrSyncState(Long userId, StateDtos.SaveStateRequest request) {
        Workspace workspace = workspaceService.getOwnedWorkspace(request.getWorkspaceId(), userId);
        User user = authService.getUserEntity(userId);
        Device device = deviceService.registerOrTouchDevice(
                user, request.getDeviceIdentifier(), request.getDeviceName(), null, null, null);

        WorkspaceState state = workspaceStateRepository.findByWorkspaceId(workspace.getId())
                .orElseGet(() -> createDefaultState(workspace, user, device));

        long serverVersion = state.getStateVersion() != null ? state.getStateVersion() : 1L;
        Long baseVersion = request.getBaseVersion();

        // Optimistic locking conflict detection:
        // If client provides a baseVersion older than the authoritative serverVersion,
        // check if another device modified it or if state actually diverges.
        if (baseVersion != null && baseVersion < serverVersion) {
            ConflictRecord conflict = new ConflictRecord();
            conflict.setWorkspace(workspace);
            conflict.setUser(user);
            conflict.setSourceDevice(device);
            conflict.setTargetDevice(state.getDevice());
            conflict.setClientVersion(baseVersion);
            conflict.setServerVersion(serverVersion);
            conflict.setClientStateJson(stateDiffEngine.buildClientRequestJson(request));
            conflict.setServerStateJson(stateDiffEngine.buildStateSnapshotJson(state));
            conflict.setDiffSummaryJson(stateDiffEngine.computeDiffSummaryJson(state, request));
            conflict.setResolutionStatus("PENDING");
            conflict = conflictRecordRepository.save(conflict);

            recordSyncHistory(workspace, user, device, request.getSyncType(), "CONFLICT",
                    baseVersion, serverVersion, 1,
                    "Version conflict detected: client base v" + baseVersion + " vs server v" + serverVersion);

            activityLogService.log(user, workspace, device, "CONFLICT_DETECTED",
                    "Detected state conflict on \"" + workspace.getTitle() + "\" (client v" + baseVersion + " vs server v" + serverVersion + ")",
                    null);

            Map<String, Object> details = new LinkedHashMap<>();
            details.put("conflictId", conflict.getId());
            details.put("workspaceId", workspace.getId());
            details.put("clientVersion", baseVersion);
            details.put("serverVersion", serverVersion);
            details.put("diffSummaryJson", conflict.getDiffSummaryJson());
            details.put("serverState", toStateDto(state));

            syncNotificationService.notifyUser(userId, "CONFLICT_DETECTED", workspace.getId(), details);

            throw new ConflictDetectedException(
                    "Conflict detected: workspace was modified on another device (server v" + serverVersion + ", your base v" + baseVersion + ").",
                    details
            );
        }

        // Apply state updates cleanly
        applyRequestToState(state, request, device);
        long nextVersion = serverVersion + 1;
        state.setStateVersion(nextVersion);
        state.setIsDirty(false);
        state.setLastActiveAt(Instant.now());
        state = workspaceStateRepository.save(state);

        workspace.setCurrentVersion(nextVersion);
        if (request.getWorkflowStage() != null && !request.getWorkflowStage().isBlank()) {
            workspace.setWorkflowStage(request.getWorkflowStage());
        }
        workspace.setLastSyncedAt(Instant.now());
        workspaceRepository.save(workspace);

        // Save version snapshot
        boolean shouldSnapshot = request.getCreateSnapshot() == null || request.getCreateSnapshot();
        if (shouldSnapshot) {
            StateVersion version = new StateVersion();
            version.setWorkspace(workspace);
            version.setUser(user);
            version.setDevice(device);
            version.setVersionNumber(nextVersion);
            version.setSnapshotJson(stateDiffEngine.buildStateSnapshotJson(state));
            version.setChangeSummary(request.getChangeSummary() != null && !request.getChangeSummary().isBlank()
                    ? request.getChangeSummary()
                    : "Synced state v" + nextVersion + " from " + device.getDeviceName());
            version.setWorkflowStage(state.getWorkflowStage());
            version.setIsRestoredVersion(false);
            stateVersionRepository.save(version);
        }

        recordSyncHistory(workspace, user, device,
                request.getSyncType() != null ? request.getSyncType() : "AUTO_SYNC",
                "SYNCED", serverVersion, nextVersion, 1,
                "Synchronized state v" + nextVersion + " from " + device.getDeviceName());

        activityLogService.log(user, workspace, device, "STATE_SYNCED",
                "Synced workspace \"" + workspace.getTitle() + "\" to v" + nextVersion, null);

        StateDtos.StateResponseDto dto = toStateDto(state);
        syncNotificationService.notifyUser(userId, "STATE_SYNCED", workspace.getId(), dto);
        return dto;
    }

    @Transactional(readOnly = true)
    public StateDtos.StateResponseDto getWorkspaceState(Long workspaceId, Long userId) {
        Workspace workspace = workspaceService.getOwnedWorkspace(workspaceId, userId);
        WorkspaceState state = workspaceStateRepository.findByWorkspaceId(workspace.getId())
                .orElseGet(() -> createTransientDefaultState(workspace));
        return toStateDto(state);
    }

    @Transactional
    public StateDtos.RestoreStateResponseDto restoreWorkspaceState(Long workspaceId, Long userId, String sessionTokenId, String deviceIdentifier) {
        Workspace workspace = workspaceService.getOwnedWorkspace(workspaceId, userId);
        User user = authService.getUserEntity(userId);
        Device device = deviceService.registerOrTouchDevice(user, deviceIdentifier, null, null, null, null);

        WorkspaceState state = workspaceStateRepository.findByWorkspaceId(workspace.getId())
                .orElseGet(() -> createDefaultState(workspace, user, device));

        if (sessionTokenId != null && !sessionTokenId.isBlank()) {
            authService.updateSessionHeartbeat(userId, sessionTokenId, workspace.getId(), state.getCurrentRoute());
        }

        activityLogService.log(user, workspace, device, "SESSION_RESTORED",
                "Restored previous session for workspace \"" + workspace.getTitle() + "\" at stage " + state.getWorkflowStage(),
                null);

        syncNotificationService.notifyUser(userId, "SESSION_RESTORED", workspace.getId(), toStateDto(state));

        StateDtos.RestoreStateResponseDto response = new StateDtos.RestoreStateResponseDto();
        response.setMessage("Your previous session has been restored. Continue where you left off.");
        response.setState(toStateDto(state));
        response.setWorkspace(workspaceService.toDto(workspace, state));
        return response;
    }

    @Transactional(noRollbackFor = ConflictDetectedException.class)
    public StateDtos.SyncBatchResultDto syncOfflineQueue(Long userId, StateDtos.OfflineQueueSyncRequest request) {
        List<StateDtos.SaveStateRequest> operations = request.getOperations() != null
                ? request.getOperations()
                : List.of();

        int syncedCount = 0;
        int conflictCount = 0;
        List<Long> conflictIds = new ArrayList<>();
        List<StateDtos.StateResponseDto> updatedStates = new ArrayList<>();

        for (StateDtos.SaveStateRequest op : operations) {
            if (op.getDeviceIdentifier() == null && request.getDeviceIdentifier() != null) {
                op.setDeviceIdentifier(request.getDeviceIdentifier());
            }
            if (op.getSyncType() == null || op.getSyncType().isBlank()) {
                op.setSyncType("OFFLINE_QUEUE_SYNC");
            }
            try {
                StateDtos.StateResponseDto saved = saveOrSyncState(userId, op);
                syncedCount++;
                updatedStates.add(saved);
            } catch (ConflictDetectedException ex) {
                conflictCount++;
                Object cid = ex.getConflictDetails() != null ? ex.getConflictDetails().get("conflictId") : null;
                if (cid != null) {
                    conflictIds.add(Long.valueOf(cid.toString()));
                }
            }
        }

        StateDtos.SyncBatchResultDto result = new StateDtos.SyncBatchResultDto();
        result.setTotalReceived(operations.size());
        result.setSyncedCount(syncedCount);
        result.setConflictCount(conflictCount);
        result.setConflictIds(conflictIds);
        result.setUpdatedStates(updatedStates);
        return result;
    }

    @Transactional(readOnly = true)
    public StateDtos.SyncStatusDto getSyncStatus(Long userId) {
        long pendingConflicts = conflictRecordRepository.countByUserIdAndResolutionStatus(userId, "PENDING");
        long totalWorkspaces = workspaceRepository.countByUserIdAndIsArchivedFalse(userId);
        long dirtyWorkspaces = workspaceStateRepository.countByUserIdAndIsDirtyTrue(userId);
        long activeDevices = deviceService.getUserDevices(userId).stream()
                .filter(d -> Boolean.TRUE.equals(d.getIsActive()))
                .count();
        Instant lastSynced = syncHistoryRepository.findTopByUserIdOrderBySyncedAtDesc(userId)
                .map(SyncHistory::getSyncedAt)
                .orElse(null);

        StateDtos.SyncStatusDto dto = new StateDtos.SyncStatusDto();
        dto.setStatus(pendingConflicts > 0 ? "CONFLICT_PENDING" : "SYNCED");
        dto.setLastSyncedAt(lastSynced);
        dto.setPendingConflicts(pendingConflicts);
        dto.setActiveDevices(activeDevices);
        dto.setTotalWorkspaces(totalWorkspaces);
        dto.setDirtyWorkspaces(dirtyWorkspaces);
        return dto;
    }

    @Transactional(readOnly = true)
    public List<HistoryDtos.SyncHistoryDto> getSyncHistory(Long userId) {
        return syncHistoryRepository.findTop50ByUserIdOrderBySyncedAtDesc(userId)
                .stream()
                .map(sh -> {
                    HistoryDtos.SyncHistoryDto dto = new HistoryDtos.SyncHistoryDto();
                    dto.setId(sh.getId());
                    dto.setWorkspaceId(sh.getWorkspace().getId());
                    dto.setWorkspaceTitle(sh.getWorkspace().getTitle());
                    dto.setDeviceName(sh.getDevice() != null ? sh.getDevice().getDeviceName() : "Web Browser");
                    dto.setSyncType(sh.getSyncType());
                    dto.setSyncStatus(sh.getSyncStatus());
                    dto.setClientVersion(sh.getClientVersion());
                    dto.setServerVersion(sh.getServerVersion());
                    dto.setItemsSynced(sh.getItemsSynced());
                    dto.setDetails(sh.getDetails());
                    dto.setSyncedAt(sh.getSyncedAt());
                    return dto;
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public HistoryDtos.DashboardSummaryDto getDashboardSummary(Long userId) {
        List<Workspace> workspaces = workspaceRepository.findByUserIdAndIsArchivedFalseOrderByUpdatedAtDesc(userId);
        List<WorkspaceDtos.WorkspaceDto> recentWorkspaces = workspaces.stream()
                .limit(6)
                .map(ws -> {
                    WorkspaceState state = workspaceStateRepository.findByWorkspaceId(ws.getId()).orElse(null);
                    return workspaceService.toDto(ws, state);
                })
                .toList();

        long activeSessions = userSessionRepository.countByUserIdAndSessionStatus(userId, "ACTIVE");
        long unsavedChanges = workspaceStateRepository.countByUserIdAndIsDirtyTrue(userId);
        long pendingConflicts = conflictRecordRepository.countByUserIdAndResolutionStatus(userId, "PENDING");
        Instant lastSync = syncHistoryRepository.findTopByUserIdOrderBySyncedAtDesc(userId)
                .map(SyncHistory::getSyncedAt)
                .orElse(null);

        HistoryDtos.UserSessionDto latestRecoverable = userSessionRepository
                .findByUserIdAndSessionStatusInOrderByLastHeartbeatAtDesc(userId, List.of("ACTIVE", "SUSPENDED"))
                .stream()
                .filter(s -> s.getWorkspace() != null)
                .findFirst()
                .map(authService::toSessionDto)
                .orElse(null);

        HistoryDtos.DashboardSummaryDto summary = new HistoryDtos.DashboardSummaryDto();
        summary.setTotalWorkspaces(workspaces.size());
        summary.setActiveSessions(activeSessions);
        summary.setUnsavedChangesCount(unsavedChanges);
        summary.setPendingConflictsCount(pendingConflicts);
        summary.setLastSynchronization(lastSync);
        summary.setRecentWorkspaces(recentWorkspaces);
        summary.setDevices(deviceService.getUserDevices(userId));
        summary.setLatestRecoverableSession(latestRecoverable);
        return summary;
    }

    public void applyRequestToState(WorkspaceState state, StateDtos.SaveStateRequest request, Device device) {
        if (device != null) {
            state.setDevice(device);
        }
        if (request.getCurrentRoute() != null) {
            state.setCurrentRoute(request.getCurrentRoute());
        }
        if (request.getSelectedComponent() != null) {
            state.setSelectedComponent(request.getSelectedComponent());
        }
        if (request.getScrollX() != null) {
            state.setScrollX(request.getScrollX());
        }
        if (request.getScrollY() != null) {
            state.setScrollY(request.getScrollY());
        }
        if (request.getFormValuesJson() != null) {
            state.setFormValuesJson(request.getFormValuesJson());
        }
        if (request.getUnsavedChangesJson() != null) {
            state.setUnsavedChangesJson(request.getUnsavedChangesJson());
        }
        if (request.getComponentsJson() != null) {
            state.setComponentsJson(request.getComponentsJson());
        }
        if (request.getTasksJson() != null) {
            state.setTasksJson(request.getTasksJson());
        }
        if (request.getNotesContent() != null) {
            state.setNotesContent(request.getNotesContent());
        }
        if (request.getTempCalculationsJson() != null) {
            state.setTempCalculationsJson(request.getTempCalculationsJson());
        }
        if (request.getWorkflowStage() != null && !request.getWorkflowStage().isBlank()) {
            state.setWorkflowStage(request.getWorkflowStage());
        }
    }

    public StateDtos.StateResponseDto toStateDto(WorkspaceState state) {
        StateDtos.StateResponseDto dto = new StateDtos.StateResponseDto();
        dto.setId(state.getId());
        dto.setWorkspaceId(state.getWorkspace().getId());
        dto.setWorkspaceTitle(state.getWorkspace().getTitle());
        dto.setUserId(state.getUser().getId());
        if (state.getDevice() != null) {
            dto.setDeviceId(state.getDevice().getId());
            dto.setDeviceName(state.getDevice().getDeviceName());
            dto.setDeviceIdentifier(state.getDevice().getDeviceIdentifier());
        }
        dto.setCurrentRoute(state.getCurrentRoute());
        dto.setSelectedComponent(state.getSelectedComponent());
        dto.setScrollX(state.getScrollX());
        dto.setScrollY(state.getScrollY());
        dto.setFormValuesJson(state.getFormValuesJson());
        dto.setUnsavedChangesJson(state.getUnsavedChangesJson());
        dto.setComponentsJson(state.getComponentsJson());
        dto.setTasksJson(state.getTasksJson());
        dto.setNotesContent(state.getNotesContent());
        dto.setTempCalculationsJson(state.getTempCalculationsJson());
        dto.setWorkflowStage(state.getWorkflowStage());
        dto.setIsDirty(state.getIsDirty());
        dto.setStateVersion(state.getStateVersion());
        dto.setLastActiveAt(state.getLastActiveAt());
        dto.setUpdatedAt(state.getUpdatedAt());
        return dto;
    }

    private WorkspaceState createDefaultState(Workspace workspace, User user, Device device) {
        WorkspaceState state = createTransientDefaultState(workspace);
        state.setUser(user);
        state.setDevice(device);
        return workspaceStateRepository.save(state);
    }

    private WorkspaceState createTransientDefaultState(Workspace workspace) {
        WorkspaceState state = new WorkspaceState();
        state.setWorkspace(workspace);
        state.setUser(workspace.getUser());
        state.setCurrentRoute("/workspaces/" + workspace.getId() + "/edit");
        state.setSelectedComponent("comp-tasks");
        state.setScrollX(0);
        state.setScrollY(0);
        state.setWorkflowStage(workspace.getWorkflowStage());
        state.setFormValuesJson("{}");
        state.setUnsavedChangesJson("{\"hasDraft\":false,\"modifiedFields\":[]}");
        state.setComponentsJson("[]");
        state.setTasksJson("[]");
        state.setNotesContent("");
        state.setTempCalculationsJson("{}");
        state.setIsDirty(false);
        state.setStateVersion(workspace.getCurrentVersion() != null ? workspace.getCurrentVersion() : 1L);
        state.setLastActiveAt(Instant.now());
        return state;
    }

    private void recordSyncHistory(Workspace workspace, User user, Device device, String syncType,
                                   String syncStatus, long clientVersion, long serverVersion, int itemsSynced, String details) {
        SyncHistory history = new SyncHistory();
        history.setWorkspace(workspace);
        history.setUser(user);
        history.setDevice(device);
        history.setSyncType(syncType != null ? syncType : "AUTO_SYNC");
        history.setSyncStatus(syncStatus);
        history.setClientVersion(clientVersion);
        history.setServerVersion(serverVersion);
        history.setItemsSynced(itemsSynced);
        history.setDetails(details);
        syncHistoryRepository.save(history);
    }
}
