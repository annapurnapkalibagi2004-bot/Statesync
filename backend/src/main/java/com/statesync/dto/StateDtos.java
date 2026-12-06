package com.statesync.dto;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public class StateDtos {

    public static class SaveStateRequest {
        @NotNull(message = "workspaceId is required")
        private Long workspaceId;

        private String deviceIdentifier;
        private String deviceName;
        private String currentRoute;
        private String selectedComponent;
        private Integer scrollX = 0;
        private Integer scrollY = 0;
        private String formValuesJson;
        private String unsavedChangesJson;
        private String componentsJson;
        private String tasksJson;
        private String notesContent;
        private String tempCalculationsJson;
        private String workflowStage;
        private Boolean isDirty = false;
        private Long baseVersion;
        private String changeSummary;
        private String syncType = "AUTO_SYNC";
        private Boolean createSnapshot = true;

        public Long getWorkspaceId() { return workspaceId; }
        public void setWorkspaceId(Long workspaceId) { this.workspaceId = workspaceId; }
        public String getDeviceIdentifier() { return deviceIdentifier; }
        public void setDeviceIdentifier(String deviceIdentifier) { this.deviceIdentifier = deviceIdentifier; }
        public String getDeviceName() { return deviceName; }
        public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
        public String getCurrentRoute() { return currentRoute; }
        public void setCurrentRoute(String currentRoute) { this.currentRoute = currentRoute; }
        public String getSelectedComponent() { return selectedComponent; }
        public void setSelectedComponent(String selectedComponent) { this.selectedComponent = selectedComponent; }
        public Integer getScrollX() { return scrollX; }
        public void setScrollX(Integer scrollX) { this.scrollX = scrollX; }
        public Integer getScrollY() { return scrollY; }
        public void setScrollY(Integer scrollY) { this.scrollY = scrollY; }
        public String getFormValuesJson() { return formValuesJson; }
        public void setFormValuesJson(String formValuesJson) { this.formValuesJson = formValuesJson; }
        public String getUnsavedChangesJson() { return unsavedChangesJson; }
        public void setUnsavedChangesJson(String unsavedChangesJson) { this.unsavedChangesJson = unsavedChangesJson; }
        public String getComponentsJson() { return componentsJson; }
        public void setComponentsJson(String componentsJson) { this.componentsJson = componentsJson; }
        public String getTasksJson() { return tasksJson; }
        public void setTasksJson(String tasksJson) { this.tasksJson = tasksJson; }
        public String getNotesContent() { return notesContent; }
        public void setNotesContent(String notesContent) { this.notesContent = notesContent; }
        public String getTempCalculationsJson() { return tempCalculationsJson; }
        public void setTempCalculationsJson(String tempCalculationsJson) { this.tempCalculationsJson = tempCalculationsJson; }
        public String getWorkflowStage() { return workflowStage; }
        public void setWorkflowStage(String workflowStage) { this.workflowStage = workflowStage; }
        public Boolean getIsDirty() { return isDirty; }
        public void setIsDirty(Boolean isDirty) { this.isDirty = isDirty; }
        public Long getBaseVersion() { return baseVersion; }
        public void setBaseVersion(Long baseVersion) { this.baseVersion = baseVersion; }
        public String getChangeSummary() { return changeSummary; }
        public void setChangeSummary(String changeSummary) { this.changeSummary = changeSummary; }
        public String getSyncType() { return syncType; }
        public void setSyncType(String syncType) { this.syncType = syncType; }
        public Boolean getCreateSnapshot() { return createSnapshot; }
        public void setCreateSnapshot(Boolean createSnapshot) { this.createSnapshot = createSnapshot; }
    }

    public static class StateResponseDto {
        private Long id;
        private Long workspaceId;
        private String workspaceTitle;
        private Long userId;
        private Long deviceId;
        private String deviceName;
        private String deviceIdentifier;
        private String currentRoute;
        private String selectedComponent;
        private Integer scrollX;
        private Integer scrollY;
        private String formValuesJson;
        private String unsavedChangesJson;
        private String componentsJson;
        private String tasksJson;
        private String notesContent;
        private String tempCalculationsJson;
        private String workflowStage;
        private Boolean isDirty;
        private Long stateVersion;
        private Instant lastActiveAt;
        private Instant updatedAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getWorkspaceId() { return workspaceId; }
        public void setWorkspaceId(Long workspaceId) { this.workspaceId = workspaceId; }
        public String getWorkspaceTitle() { return workspaceTitle; }
        public void setWorkspaceTitle(String workspaceTitle) { this.workspaceTitle = workspaceTitle; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public Long getDeviceId() { return deviceId; }
        public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }
        public String getDeviceName() { return deviceName; }
        public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
        public String getDeviceIdentifier() { return deviceIdentifier; }
        public void setDeviceIdentifier(String deviceIdentifier) { this.deviceIdentifier = deviceIdentifier; }
        public String getCurrentRoute() { return currentRoute; }
        public void setCurrentRoute(String currentRoute) { this.currentRoute = currentRoute; }
        public String getSelectedComponent() { return selectedComponent; }
        public void setSelectedComponent(String selectedComponent) { this.selectedComponent = selectedComponent; }
        public Integer getScrollX() { return scrollX; }
        public void setScrollX(Integer scrollX) { this.scrollX = scrollX; }
        public Integer getScrollY() { return scrollY; }
        public void setScrollY(Integer scrollY) { this.scrollY = scrollY; }
        public String getFormValuesJson() { return formValuesJson; }
        public void setFormValuesJson(String formValuesJson) { this.formValuesJson = formValuesJson; }
        public String getUnsavedChangesJson() { return unsavedChangesJson; }
        public void setUnsavedChangesJson(String unsavedChangesJson) { this.unsavedChangesJson = unsavedChangesJson; }
        public String getComponentsJson() { return componentsJson; }
        public void setComponentsJson(String componentsJson) { this.componentsJson = componentsJson; }
        public String getTasksJson() { return tasksJson; }
        public void setTasksJson(String tasksJson) { this.tasksJson = tasksJson; }
        public String getNotesContent() { return notesContent; }
        public void setNotesContent(String notesContent) { this.notesContent = notesContent; }
        public String getTempCalculationsJson() { return tempCalculationsJson; }
        public void setTempCalculationsJson(String tempCalculationsJson) { this.tempCalculationsJson = tempCalculationsJson; }
        public String getWorkflowStage() { return workflowStage; }
        public void setWorkflowStage(String workflowStage) { this.workflowStage = workflowStage; }
        public Boolean getIsDirty() { return isDirty; }
        public void setIsDirty(Boolean isDirty) { this.isDirty = isDirty; }
        public Long getStateVersion() { return stateVersion; }
        public void setStateVersion(Long stateVersion) { this.stateVersion = stateVersion; }
        public Instant getLastActiveAt() { return lastActiveAt; }
        public void setLastActiveAt(Instant lastActiveAt) { this.lastActiveAt = lastActiveAt; }
        public Instant getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    }

    public static class RestoreStateResponseDto {
        private String message;
        private StateResponseDto state;
        private WorkspaceDtos.WorkspaceDto workspace;

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public StateResponseDto getState() { return state; }
        public void setState(StateResponseDto state) { this.state = state; }
        public WorkspaceDtos.WorkspaceDto getWorkspace() { return workspace; }
        public void setWorkspace(WorkspaceDtos.WorkspaceDto workspace) { this.workspace = workspace; }
    }

    public static class OfflineQueueSyncRequest {
        private String deviceIdentifier;
        private List<SaveStateRequest> operations;

        public String getDeviceIdentifier() { return deviceIdentifier; }
        public void setDeviceIdentifier(String deviceIdentifier) { this.deviceIdentifier = deviceIdentifier; }
        public List<SaveStateRequest> getOperations() { return operations; }
        public void setOperations(List<SaveStateRequest> operations) { this.operations = operations; }
    }

    public static class SyncBatchResultDto {
        private int totalReceived;
        private int syncedCount;
        private int conflictCount;
        private List<Long> conflictIds;
        private List<StateResponseDto> updatedStates;

        public int getTotalReceived() { return totalReceived; }
        public void setTotalReceived(int totalReceived) { this.totalReceived = totalReceived; }
        public int getSyncedCount() { return syncedCount; }
        public void setSyncedCount(int syncedCount) { this.syncedCount = syncedCount; }
        public int getConflictCount() { return conflictCount; }
        public void setConflictCount(int conflictCount) { this.conflictCount = conflictCount; }
        public List<Long> getConflictIds() { return conflictIds; }
        public void setConflictIds(List<Long> conflictIds) { this.conflictIds = conflictIds; }
        public List<StateResponseDto> getUpdatedStates() { return updatedStates; }
        public void setUpdatedStates(List<StateResponseDto> updatedStates) { this.updatedStates = updatedStates; }
    }

    public static class SyncStatusDto {
        private String status;
        private Instant lastSyncedAt;
        private long pendingConflicts;
        private long activeDevices;
        private long totalWorkspaces;
        private long dirtyWorkspaces;

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public Instant getLastSyncedAt() { return lastSyncedAt; }
        public void setLastSyncedAt(Instant lastSyncedAt) { this.lastSyncedAt = lastSyncedAt; }
        public long getPendingConflicts() { return pendingConflicts; }
        public void setPendingConflicts(long pendingConflicts) { this.pendingConflicts = pendingConflicts; }
        public long getActiveDevices() { return activeDevices; }
        public void setActiveDevices(long activeDevices) { this.activeDevices = activeDevices; }
        public long getTotalWorkspaces() { return totalWorkspaces; }
        public void setTotalWorkspaces(long totalWorkspaces) { this.totalWorkspaces = totalWorkspaces; }
        public long getDirtyWorkspaces() { return dirtyWorkspaces; }
        public void setDirtyWorkspaces(long dirtyWorkspaces) { this.dirtyWorkspaces = dirtyWorkspaces; }
    }
}
