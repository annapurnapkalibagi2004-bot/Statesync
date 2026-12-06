package com.statesync.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.statesync.dto.ConflictDtos;
import com.statesync.dto.StateDtos;
import com.statesync.entity.*;
import com.statesync.exception.BadRequestException;
import com.statesync.exception.ResourceNotFoundException;
import com.statesync.exception.UnauthorizedAccessException;
import com.statesync.repository.ConflictRecordRepository;
import com.statesync.repository.StateVersionRepository;
import com.statesync.repository.WorkspaceRepository;
import com.statesync.repository.WorkspaceStateRepository;
import com.statesync.synchronization.StateDiffEngine;
import com.statesync.websocket.SyncNotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class ConflictService {

    private final ConflictRecordRepository conflictRecordRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceStateRepository workspaceStateRepository;
    private final StateVersionRepository stateVersionRepository;
    private final AuthService authService;
    private final DeviceService deviceService;
    private final ActivityLogService activityLogService;
    private final StateDiffEngine stateDiffEngine;
    private final StateSyncService stateSyncService;
    private final SyncNotificationService syncNotificationService;
    private final ObjectMapper objectMapper;

    public ConflictService(ConflictRecordRepository conflictRecordRepository,
                           WorkspaceRepository workspaceRepository,
                           WorkspaceStateRepository workspaceStateRepository,
                           StateVersionRepository stateVersionRepository,
                           AuthService authService,
                           DeviceService deviceService,
                           ActivityLogService activityLogService,
                           StateDiffEngine stateDiffEngine,
                           StateSyncService stateSyncService,
                           SyncNotificationService syncNotificationService,
                           ObjectMapper objectMapper) {
        this.conflictRecordRepository = conflictRecordRepository;
        this.workspaceRepository = workspaceRepository;
        this.workspaceStateRepository = workspaceStateRepository;
        this.stateVersionRepository = stateVersionRepository;
        this.authService = authService;
        this.deviceService = deviceService;
        this.activityLogService = activityLogService;
        this.stateDiffEngine = stateDiffEngine;
        this.stateSyncService = stateSyncService;
        this.syncNotificationService = syncNotificationService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<ConflictDtos.ConflictDto> getUserConflicts(Long userId) {
        return conflictRecordRepository.findByUserIdOrderByDetectedAtDesc(userId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public StateDtos.StateResponseDto resolveConflict(Long userId, ConflictDtos.ResolveConflictRequest request) {
        ConflictRecord conflict = conflictRecordRepository.findById(request.getConflictId())
                .orElseThrow(() -> new ResourceNotFoundException("Conflict record not found"));

        if (!conflict.getUser().getId().equals(userId)) {
            throw new UnauthorizedAccessException("You do not have permission to resolve this conflict");
        }

        Workspace workspace = conflict.getWorkspace();
        User user = authService.getUserEntity(userId);
        Device device = deviceService.registerOrTouchDevice(user, request.getDeviceIdentifier(), null, null, null, null);
        WorkspaceState state = workspaceStateRepository.findByWorkspaceId(workspace.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Workspace state not found"));

        String choice = request.getResolutionChoice().trim().toUpperCase();
        switch (choice) {
            case "KEEP_SERVER" -> {
                // Keep authoritative server state, bump version to mark conflict resolved
            }
            case "USE_CLIENT" -> {
                applySnapshotJsonToState(state, conflict.getClientStateJson());
            }
            case "MANUAL_MERGE" -> {
                if (request.getMergedState() == null) {
                    throw new BadRequestException("mergedState payload is required for MANUAL_MERGE");
                }
                stateSyncService.applyRequestToState(state, request.getMergedState(), device);
            }
            case "RESTORE_VERSION" -> {
                if (request.getRestoreVersionNumber() == null) {
                    throw new BadRequestException("restoreVersionNumber is required for RESTORE_VERSION");
                }
                StateVersion version = stateVersionRepository
                        .findByWorkspaceIdAndVersionNumber(workspace.getId(), request.getRestoreVersionNumber())
                        .orElseThrow(() -> new ResourceNotFoundException("Version not found: v" + request.getRestoreVersionNumber()));
                applySnapshotJsonToState(state, version.getSnapshotJson());
            }
            default -> throw new BadRequestException("Unsupported resolutionChoice: " + choice);
        }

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

        String resolvedSnapshot = stateDiffEngine.buildStateSnapshotJson(state);

        StateVersion versionSnapshot = new StateVersion();
        versionSnapshot.setWorkspace(workspace);
        versionSnapshot.setUser(user);
        versionSnapshot.setDevice(device);
        versionSnapshot.setVersionNumber(nextVersion);
        versionSnapshot.setSnapshotJson(resolvedSnapshot);
        versionSnapshot.setChangeSummary("Resolved conflict #" + conflict.getId() + " via " + choice);
        versionSnapshot.setWorkflowStage(state.getWorkflowStage());
        versionSnapshot.setIsRestoredVersion("RESTORE_VERSION".equals(choice));
        stateVersionRepository.save(versionSnapshot);

        conflict.setResolutionStatus("RESOLVED");
        conflict.setResolutionChoice(choice);
        conflict.setResolvedStateJson(resolvedSnapshot);
        conflict.setResolvedByUser(user);
        conflict.setResolvedAt(Instant.now());
        conflictRecordRepository.save(conflict);

        activityLogService.log(user, workspace, device, "CONFLICT_RESOLVED",
                "Resolved conflict #" + conflict.getId() + " on \"" + workspace.getTitle() + "\" using " + choice,
                null);

        StateDtos.StateResponseDto resultDto = stateSyncService.toStateDto(state);
        syncNotificationService.notifyUser(userId, "CONFLICT_RESOLVED", workspace.getId(), resultDto);
        return resultDto;
    }

    public void applySnapshotJsonToState(WorkspaceState state, String snapshotJson) {
        try {
            Map<String, Object> map = objectMapper.readValue(snapshotJson, new TypeReference<>() {});
            if (map.get("currentRoute") != null) state.setCurrentRoute(map.get("currentRoute").toString());
            if (map.get("selectedComponent") != null) state.setSelectedComponent(map.get("selectedComponent").toString());
            if (map.get("scrollX") != null) state.setScrollX(Integer.parseInt(map.get("scrollX").toString()));
            if (map.get("scrollY") != null) state.setScrollY(Integer.parseInt(map.get("scrollY").toString()));
            if (map.get("workflowStage") != null) state.setWorkflowStage(map.get("workflowStage").toString());
            if (map.get("formValuesJson") != null) state.setFormValuesJson(asJsonString(map.get("formValuesJson")));
            if (map.get("unsavedChangesJson") != null) state.setUnsavedChangesJson(asJsonString(map.get("unsavedChangesJson")));
            if (map.get("componentsJson") != null) state.setComponentsJson(asJsonString(map.get("componentsJson")));
            if (map.get("tasksJson") != null) state.setTasksJson(asJsonString(map.get("tasksJson")));
            if (map.get("notesContent") != null) state.setNotesContent(map.get("notesContent").toString());
            if (map.get("tempCalculationsJson") != null) state.setTempCalculationsJson(asJsonString(map.get("tempCalculationsJson")));
        } catch (Exception ex) {
            throw new BadRequestException("Failed to parse state snapshot JSON: " + ex.getMessage());
        }
    }

    private String asJsonString(Object val) throws Exception {
        if (val instanceof String str) {
            return str;
        }
        return objectMapper.writeValueAsString(val);
    }

    private ConflictDtos.ConflictDto toDto(ConflictRecord c) {
        ConflictDtos.ConflictDto dto = new ConflictDtos.ConflictDto();
        dto.setId(c.getId());
        dto.setWorkspaceId(c.getWorkspace().getId());
        dto.setWorkspaceTitle(c.getWorkspace().getTitle());
        dto.setSourceDeviceName(c.getSourceDevice() != null ? c.getSourceDevice().getDeviceName() : "Incoming Device");
        dto.setTargetDeviceName(c.getTargetDevice() != null ? c.getTargetDevice().getDeviceName() : "Server Device");
        dto.setClientVersion(c.getClientVersion());
        dto.setServerVersion(c.getServerVersion());
        dto.setClientStateJson(c.getClientStateJson());
        dto.setServerStateJson(c.getServerStateJson());
        dto.setDiffSummaryJson(c.getDiffSummaryJson());
        dto.setResolutionStatus(c.getResolutionStatus());
        dto.setResolutionChoice(c.getResolutionChoice());
        dto.setResolvedStateJson(c.getResolvedStateJson());
        dto.setDetectedAt(c.getDetectedAt());
        dto.setResolvedAt(c.getResolvedAt());
        return dto;
    }
}
