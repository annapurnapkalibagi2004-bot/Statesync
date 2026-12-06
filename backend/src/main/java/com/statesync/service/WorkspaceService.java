package com.statesync.service;

import com.statesync.dto.WorkspaceDtos;
import com.statesync.entity.*;
import com.statesync.exception.ResourceNotFoundException;
import com.statesync.exception.UnauthorizedAccessException;
import com.statesync.repository.ActivityLogRepository;
import com.statesync.repository.ConflictRecordRepository;
import com.statesync.repository.StateVersionRepository;
import com.statesync.repository.SyncHistoryRepository;
import com.statesync.repository.UserSessionRepository;
import com.statesync.repository.WorkspaceRepository;
import com.statesync.repository.WorkspaceStateRepository;
import com.statesync.synchronization.StateDiffEngine;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceStateRepository workspaceStateRepository;
    private final StateVersionRepository stateVersionRepository;
    private final SyncHistoryRepository syncHistoryRepository;
    private final ConflictRecordRepository conflictRecordRepository;
    private final UserSessionRepository userSessionRepository;
    private final ActivityLogRepository activityLogRepository;
    private final AuthService authService;
    private final DeviceService deviceService;
    private final ActivityLogService activityLogService;
    private final StateDiffEngine stateDiffEngine;

    public WorkspaceService(WorkspaceRepository workspaceRepository,
                            WorkspaceStateRepository workspaceStateRepository,
                            StateVersionRepository stateVersionRepository,
                            SyncHistoryRepository syncHistoryRepository,
                            ConflictRecordRepository conflictRecordRepository,
                            UserSessionRepository userSessionRepository,
                            ActivityLogRepository activityLogRepository,
                            AuthService authService,
                            DeviceService deviceService,
                            ActivityLogService activityLogService,
                            StateDiffEngine stateDiffEngine) {
        this.workspaceRepository = workspaceRepository;
        this.workspaceStateRepository = workspaceStateRepository;
        this.stateVersionRepository = stateVersionRepository;
        this.syncHistoryRepository = syncHistoryRepository;
        this.conflictRecordRepository = conflictRecordRepository;
        this.userSessionRepository = userSessionRepository;
        this.activityLogRepository = activityLogRepository;
        this.authService = authService;
        this.deviceService = deviceService;
        this.activityLogService = activityLogService;
        this.stateDiffEngine = stateDiffEngine;
    }

    @Transactional
    public WorkspaceDtos.WorkspaceDto createWorkspace(Long userId, WorkspaceDtos.CreateWorkspaceRequest request) {
        User user = authService.getUserEntity(userId);
        Device device = deviceService.registerOrTouchDevice(
                user, request.getDeviceIdentifier(), null, null, null, null);

        Workspace workspace = new Workspace();
        workspace.setUser(user);
        workspace.setTitle(request.getTitle().trim());
        workspace.setDescription(request.getDescription());
        workspace.setCategory(request.getCategory() != null && !request.getCategory().isBlank() ? request.getCategory() : "General");
        workspace.setWorkflowStage(request.getWorkflowStage() != null && !request.getWorkflowStage().isBlank() ? request.getWorkflowStage() : "PLANNING");
        workspace.setStatus("ACTIVE");
        workspace.setLayoutConfig(request.getLayoutConfig() != null ? request.getLayoutConfig() : "{\"columns\":2,\"theme\":\"light\"}");
        workspace.setCurrentVersion(1L);
        workspace.setLastSyncedAt(Instant.now());
        workspace = workspaceRepository.save(workspace);

        WorkspaceState initialState = new WorkspaceState();
        initialState.setWorkspace(workspace);
        initialState.setUser(user);
        initialState.setDevice(device);
        initialState.setCurrentRoute("/workspaces/" + workspace.getId() + "/edit");
        initialState.setSelectedComponent("comp-tasks");
        initialState.setScrollX(0);
        initialState.setScrollY(0);
        initialState.setWorkflowStage(workspace.getWorkflowStage());
        initialState.setFormValuesJson("{}");
        initialState.setUnsavedChangesJson("{\"hasDraft\":false,\"modifiedFields\":[]}");
        initialState.setComponentsJson("[{\"id\":\"comp-tasks\",\"type\":\"TASK_BOARD\",\"title\":\"Workflow Tasks\",\"x\":0,\"y\":0,\"w\":6},{\"id\":\"comp-calc\",\"type\":\"CALCULATOR\",\"title\":\"Temporary Estimator\",\"x\":6,\"y\":0,\"w\":6},{\"id\":\"comp-notes\",\"type\":\"NOTES\",\"title\":\"Session Notes\",\"x\":0,\"y\":1,\"w\":12}]");
        initialState.setTasksJson("[]");
        initialState.setNotesContent("");
        initialState.setTempCalculationsJson("{\"baseAmount\":0,\"taxRate\":0,\"discount\":0,\"estimatedTotal\":0}");
        initialState.setIsDirty(false);
        initialState.setStateVersion(1L);
        initialState.setLastActiveAt(Instant.now());
        initialState = workspaceStateRepository.save(initialState);

        StateVersion v1 = new StateVersion();
        v1.setWorkspace(workspace);
        v1.setUser(user);
        v1.setDevice(device);
        v1.setVersionNumber(1L);
        v1.setSnapshotJson(stateDiffEngine.buildStateSnapshotJson(initialState));
        v1.setChangeSummary("Workspace initialized");
        v1.setWorkflowStage(workspace.getWorkflowStage());
        v1.setIsRestoredVersion(false);
        stateVersionRepository.save(v1);

        activityLogService.log(user, workspace, device, "WORKSPACE_CREATED",
                "Created workspace \"" + workspace.getTitle() + "\"", null);

        return toDto(workspace, initialState);
    }

    @Transactional(readOnly = true)
    public List<WorkspaceDtos.WorkspaceDto> getUserWorkspaces(Long userId) {
        return workspaceRepository.findByUserIdAndIsArchivedFalseOrderByUpdatedAtDesc(userId)
                .stream()
                .map(ws -> {
                    WorkspaceState state = workspaceStateRepository.findByWorkspaceId(ws.getId()).orElse(null);
                    return toDto(ws, state);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public WorkspaceDtos.WorkspaceDto getWorkspace(Long workspaceId, Long userId) {
        Workspace ws = getOwnedWorkspace(workspaceId, userId);
        WorkspaceState state = workspaceStateRepository.findByWorkspaceId(ws.getId()).orElse(null);
        return toDto(ws, state);
    }

    @Transactional
    public WorkspaceDtos.WorkspaceDto updateWorkspace(Long workspaceId, Long userId, WorkspaceDtos.UpdateWorkspaceRequest request) {
        Workspace ws = getOwnedWorkspace(workspaceId, userId);
        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            ws.setTitle(request.getTitle().trim());
        }
        if (request.getDescription() != null) {
            ws.setDescription(request.getDescription());
        }
        if (request.getCategory() != null && !request.getCategory().isBlank()) {
            ws.setCategory(request.getCategory());
        }
        if (request.getWorkflowStage() != null && !request.getWorkflowStage().isBlank()) {
            ws.setWorkflowStage(request.getWorkflowStage());
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            ws.setStatus(request.getStatus());
        }
        if (request.getLayoutConfig() != null) {
            ws.setLayoutConfig(request.getLayoutConfig());
        }
        if (request.getIsArchived() != null) {
            ws.setIsArchived(request.getIsArchived());
        }
        ws = workspaceRepository.save(ws);
        WorkspaceState state = workspaceStateRepository.findByWorkspaceId(ws.getId()).orElse(null);

        activityLogService.log(ws.getUser(), ws, null, "WORKSPACE_UPDATED",
                "Updated metadata for workspace \"" + ws.getTitle() + "\"", null);

        return toDto(ws, state);
    }

    @Transactional
    public void deleteWorkspace(Long workspaceId, Long userId) {
        Workspace ws = getOwnedWorkspace(workspaceId, userId);
        userSessionRepository.clearWorkspaceReference(workspaceId);
        activityLogRepository.clearWorkspaceReference(workspaceId);
        conflictRecordRepository.deleteByWorkspaceId(workspaceId);
        syncHistoryRepository.deleteByWorkspaceId(workspaceId);
        stateVersionRepository.deleteByWorkspaceId(workspaceId);
        workspaceStateRepository.deleteByWorkspaceId(workspaceId);
        activityLogService.log(ws.getUser(), null, null, "WORKSPACE_DELETED",
                "Deleted workspace \"" + ws.getTitle() + "\"", null);
        workspaceRepository.delete(ws);
    }

    public Workspace getOwnedWorkspace(Long workspaceId, Long userId) {
        Workspace ws = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException("Workspace not found with id: " + workspaceId));
        if (!ws.getUser().getId().equals(userId)) {
            throw new UnauthorizedAccessException("You do not have permission to access this workspace");
        }
        return ws;
    }

    public WorkspaceDtos.WorkspaceDto toDto(Workspace ws, WorkspaceState state) {
        WorkspaceDtos.WorkspaceDto dto = new WorkspaceDtos.WorkspaceDto();
        dto.setId(ws.getId());
        dto.setUserId(ws.getUser().getId());
        dto.setTitle(ws.getTitle());
        dto.setDescription(ws.getDescription());
        dto.setCategory(ws.getCategory());
        dto.setWorkflowStage(ws.getWorkflowStage());
        dto.setStatus(ws.getStatus());
        dto.setLayoutConfig(ws.getLayoutConfig());
        dto.setIsArchived(ws.getIsArchived());
        dto.setCurrentVersion(ws.getCurrentVersion());
        dto.setLastSyncedAt(ws.getLastSyncedAt());
        dto.setCreatedAt(ws.getCreatedAt());
        dto.setUpdatedAt(ws.getUpdatedAt());
        if (state != null) {
            dto.setHasUnsavedChanges(state.getIsDirty());
            dto.setLastRoute(state.getCurrentRoute());
            dto.setLastDeviceName(state.getDevice() != null ? state.getDevice().getDeviceName() : "Web Browser");
        }
        return dto;
    }
}
