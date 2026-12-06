package com.statesync.service;

import com.statesync.dto.HistoryDtos;
import com.statesync.dto.StateDtos;
import com.statesync.entity.*;
import com.statesync.exception.ResourceNotFoundException;
import com.statesync.repository.StateVersionRepository;
import com.statesync.repository.WorkspaceRepository;
import com.statesync.repository.WorkspaceStateRepository;
import com.statesync.synchronization.StateDiffEngine;
import com.statesync.websocket.SyncNotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class VersionHistoryService {

    private final StateVersionRepository stateVersionRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceStateRepository workspaceStateRepository;
    private final WorkspaceService workspaceService;
    private final AuthService authService;
    private final DeviceService deviceService;
    private final ConflictService conflictService;
    private final StateSyncService stateSyncService;
    private final ActivityLogService activityLogService;
    private final StateDiffEngine stateDiffEngine;
    private final SyncNotificationService syncNotificationService;

    public VersionHistoryService(StateVersionRepository stateVersionRepository,
                                 WorkspaceRepository workspaceRepository,
                                 WorkspaceStateRepository workspaceStateRepository,
                                 WorkspaceService workspaceService,
                                 AuthService authService,
                                 DeviceService deviceService,
                                 ConflictService conflictService,
                                 StateSyncService stateSyncService,
                                 ActivityLogService activityLogService,
                                 StateDiffEngine stateDiffEngine,
                                 SyncNotificationService syncNotificationService) {
        this.stateVersionRepository = stateVersionRepository;
        this.workspaceRepository = workspaceRepository;
        this.workspaceStateRepository = workspaceStateRepository;
        this.workspaceService = workspaceService;
        this.authService = authService;
        this.deviceService = deviceService;
        this.conflictService = conflictService;
        this.stateSyncService = stateSyncService;
        this.activityLogService = activityLogService;
        this.stateDiffEngine = stateDiffEngine;
        this.syncNotificationService = syncNotificationService;
    }

    @Transactional(readOnly = true)
    public List<HistoryDtos.StateVersionDto> getWorkspaceVersions(Long workspaceId, Long userId) {
        workspaceService.getOwnedWorkspace(workspaceId, userId);
        return stateVersionRepository.findByWorkspaceIdAndUserIdOrderByVersionNumberDesc(workspaceId, userId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public HistoryDtos.StateVersionDto getVersion(Long workspaceId, Long versionId, Long userId) {
        workspaceService.getOwnedWorkspace(workspaceId, userId);
        StateVersion version = stateVersionRepository.findByIdAndWorkspaceIdAndUserId(versionId, workspaceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Version not found"));
        return toDto(version);
    }

    @Transactional
    public StateDtos.StateResponseDto restoreVersion(Long userId, HistoryDtos.RestoreVersionRequest request) {
        Workspace workspace = workspaceService.getOwnedWorkspace(request.getWorkspaceId(), userId);
        User user = authService.getUserEntity(userId);
        Device device = deviceService.registerOrTouchDevice(user, request.getDeviceIdentifier(), null, null, null, null);

        StateVersion targetVersion = stateVersionRepository
                .findByIdAndWorkspaceIdAndUserId(request.getVersionId(), workspace.getId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Target version not found"));

        WorkspaceState state = workspaceStateRepository.findByWorkspaceId(workspace.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Workspace state not found"));

        conflictService.applySnapshotJsonToState(state, targetVersion.getSnapshotJson());

        long nextVersion = (state.getStateVersion() != null ? state.getStateVersion() : 1L) + 1;
        state.setDevice(device);
        state.setStateVersion(nextVersion);
        state.setIsDirty(false);
        state.setLastActiveAt(Instant.now());
        state = workspaceStateRepository.save(state);

        workspace.setCurrentVersion(nextVersion);
        workspace.setWorkflowStage(state.getWorkflowStage());
        workspace.setLastSyncedAt(Instant.now());
        workspaceRepository.save(workspace);

        StateVersion restoredEntry = new StateVersion();
        restoredEntry.setWorkspace(workspace);
        restoredEntry.setUser(user);
        restoredEntry.setDevice(device);
        restoredEntry.setVersionNumber(nextVersion);
        restoredEntry.setSnapshotJson(stateDiffEngine.buildStateSnapshotJson(state));
        restoredEntry.setChangeSummary("Restored from version v" + targetVersion.getVersionNumber());
        restoredEntry.setWorkflowStage(state.getWorkflowStage());
        restoredEntry.setIsRestoredVersion(true);
        stateVersionRepository.save(restoredEntry);

        activityLogService.log(user, workspace, device, "VERSION_RESTORED",
                "Restored workspace \"" + workspace.getTitle() + "\" from v" + targetVersion.getVersionNumber() + " to v" + nextVersion,
                null);

        StateDtos.StateResponseDto dto = stateSyncService.toStateDto(state);
        syncNotificationService.notifyUser(userId, "VERSION_RESTORED", workspace.getId(), dto);
        return dto;
    }

    private HistoryDtos.StateVersionDto toDto(StateVersion v) {
        HistoryDtos.StateVersionDto dto = new HistoryDtos.StateVersionDto();
        dto.setId(v.getId());
        dto.setWorkspaceId(v.getWorkspace().getId());
        dto.setVersionNumber(v.getVersionNumber());
        dto.setSnapshotJson(v.getSnapshotJson());
        dto.setChangeSummary(v.getChangeSummary());
        dto.setWorkflowStage(v.getWorkflowStage());
        dto.setIsRestoredVersion(v.getIsRestoredVersion());
        dto.setDeviceName(v.getDevice() != null ? v.getDevice().getDeviceName() : "Web Browser");
        dto.setCreatedAt(v.getCreatedAt());
        return dto;
    }
}
