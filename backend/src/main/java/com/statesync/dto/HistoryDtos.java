package com.statesync.dto;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public class HistoryDtos {

    public static class StateVersionDto {
        private Long id;
        private Long workspaceId;
        private Long versionNumber;
        private String snapshotJson;
        private String changeSummary;
        private String workflowStage;
        private Boolean isRestoredVersion;
        private String deviceName;
        private Instant createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getWorkspaceId() { return workspaceId; }
        public void setWorkspaceId(Long workspaceId) { this.workspaceId = workspaceId; }
        public Long getVersionNumber() { return versionNumber; }
        public void setVersionNumber(Long versionNumber) { this.versionNumber = versionNumber; }
        public String getSnapshotJson() { return snapshotJson; }
        public void setSnapshotJson(String snapshotJson) { this.snapshotJson = snapshotJson; }
        public String getChangeSummary() { return changeSummary; }
        public void setChangeSummary(String changeSummary) { this.changeSummary = changeSummary; }
        public String getWorkflowStage() { return workflowStage; }
        public void setWorkflowStage(String workflowStage) { this.workflowStage = workflowStage; }
        public Boolean getIsRestoredVersion() { return isRestoredVersion; }
        public void setIsRestoredVersion(Boolean isRestoredVersion) { this.isRestoredVersion = isRestoredVersion; }
        public String getDeviceName() { return deviceName; }
        public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    }

    public static class RestoreVersionRequest {
        @NotNull(message = "workspaceId is required")
        private Long workspaceId;
        @NotNull(message = "versionId is required")
        private Long versionId;
        private String deviceIdentifier;

        public Long getWorkspaceId() { return workspaceId; }
        public void setWorkspaceId(Long workspaceId) { this.workspaceId = workspaceId; }
        public Long getVersionId() { return versionId; }
        public void setVersionId(Long versionId) { this.versionId = versionId; }
        public String getDeviceIdentifier() { return deviceIdentifier; }
        public void setDeviceIdentifier(String deviceIdentifier) { this.deviceIdentifier = deviceIdentifier; }
    }

    public static class UserSessionDto {
        private Long id;
        private Long workspaceId;
        private String workspaceTitle;
        private String workflowStage;
        private String deviceName;
        private String deviceType;
        private String browserInfo;
        private String sessionTokenId;
        private String lastRoute;
        private String sessionStatus;
        private Instant startedAt;
        private Instant lastHeartbeatAt;
        private Instant endedAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getWorkspaceId() { return workspaceId; }
        public void setWorkspaceId(Long workspaceId) { this.workspaceId = workspaceId; }
        public String getWorkspaceTitle() { return workspaceTitle; }
        public void setWorkspaceTitle(String workspaceTitle) { this.workspaceTitle = workspaceTitle; }
        public String getWorkflowStage() { return workflowStage; }
        public void setWorkflowStage(String workflowStage) { this.workflowStage = workflowStage; }
        public String getDeviceName() { return deviceName; }
        public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
        public String getDeviceType() { return deviceType; }
        public void setDeviceType(String deviceType) { this.deviceType = deviceType; }
        public String getBrowserInfo() { return browserInfo; }
        public void setBrowserInfo(String browserInfo) { this.browserInfo = browserInfo; }
        public String getSessionTokenId() { return sessionTokenId; }
        public void setSessionTokenId(String sessionTokenId) { this.sessionTokenId = sessionTokenId; }
        public String getLastRoute() { return lastRoute; }
        public void setLastRoute(String lastRoute) { this.lastRoute = lastRoute; }
        public String getSessionStatus() { return sessionStatus; }
        public void setSessionStatus(String sessionStatus) { this.sessionStatus = sessionStatus; }
        public Instant getStartedAt() { return startedAt; }
        public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
        public Instant getLastHeartbeatAt() { return lastHeartbeatAt; }
        public void setLastHeartbeatAt(Instant lastHeartbeatAt) { this.lastHeartbeatAt = lastHeartbeatAt; }
        public Instant getEndedAt() { return endedAt; }
        public void setEndedAt(Instant endedAt) { this.endedAt = endedAt; }
    }

    public static class ActivityLogDto {
        private Long id;
        private Long workspaceId;
        private String workspaceTitle;
        private String deviceName;
        private String actionType;
        private String description;
        private String metadataJson;
        private Instant createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getWorkspaceId() { return workspaceId; }
        public void setWorkspaceId(Long workspaceId) { this.workspaceId = workspaceId; }
        public String getWorkspaceTitle() { return workspaceTitle; }
        public void setWorkspaceTitle(String workspaceTitle) { this.workspaceTitle = workspaceTitle; }
        public String getDeviceName() { return deviceName; }
        public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
        public String getActionType() { return actionType; }
        public void setActionType(String actionType) { this.actionType = actionType; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getMetadataJson() { return metadataJson; }
        public void setMetadataJson(String metadataJson) { this.metadataJson = metadataJson; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    }

    public static class SyncHistoryDto {
        private Long id;
        private Long workspaceId;
        private String workspaceTitle;
        private String deviceName;
        private String syncType;
        private String syncStatus;
        private Long clientVersion;
        private Long serverVersion;
        private Integer itemsSynced;
        private String details;
        private Instant syncedAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getWorkspaceId() { return workspaceId; }
        public void setWorkspaceId(Long workspaceId) { this.workspaceId = workspaceId; }
        public String getWorkspaceTitle() { return workspaceTitle; }
        public void setWorkspaceTitle(String workspaceTitle) { this.workspaceTitle = workspaceTitle; }
        public String getDeviceName() { return deviceName; }
        public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
        public String getSyncType() { return syncType; }
        public void setSyncType(String syncType) { this.syncType = syncType; }
        public String getSyncStatus() { return syncStatus; }
        public void setSyncStatus(String syncStatus) { this.syncStatus = syncStatus; }
        public Long getClientVersion() { return clientVersion; }
        public void setClientVersion(Long clientVersion) { this.clientVersion = clientVersion; }
        public Long getServerVersion() { return serverVersion; }
        public void setServerVersion(Long serverVersion) { this.serverVersion = serverVersion; }
        public Integer getItemsSynced() { return itemsSynced; }
        public void setItemsSynced(Integer itemsSynced) { this.itemsSynced = itemsSynced; }
        public String getDetails() { return details; }
        public void setDetails(String details) { this.details = details; }
        public Instant getSyncedAt() { return syncedAt; }
        public void setSyncedAt(Instant syncedAt) { this.syncedAt = syncedAt; }
    }

    public static class DashboardSummaryDto {
        private long totalWorkspaces;
        private long activeSessions;
        private long unsavedChangesCount;
        private long pendingConflictsCount;
        private Instant lastSynchronization;
        private List<WorkspaceDtos.WorkspaceDto> recentWorkspaces;
        private List<AuthDtos.DeviceDto> devices;
        private UserSessionDto latestRecoverableSession;

        public long getTotalWorkspaces() { return totalWorkspaces; }
        public void setTotalWorkspaces(long totalWorkspaces) { this.totalWorkspaces = totalWorkspaces; }
        public long getActiveSessions() { return activeSessions; }
        public void setActiveSessions(long activeSessions) { this.activeSessions = activeSessions; }
        public long getUnsavedChangesCount() { return unsavedChangesCount; }
        public void setUnsavedChangesCount(long unsavedChangesCount) { this.unsavedChangesCount = unsavedChangesCount; }
        public long getPendingConflictsCount() { return pendingConflictsCount; }
        public void setPendingConflictsCount(long pendingConflictsCount) { this.pendingConflictsCount = pendingConflictsCount; }
        public Instant getLastSynchronization() { return lastSynchronization; }
        public void setLastSynchronization(Instant lastSynchronization) { this.lastSynchronization = lastSynchronization; }
        public List<WorkspaceDtos.WorkspaceDto> getRecentWorkspaces() { return recentWorkspaces; }
        public void setRecentWorkspaces(List<WorkspaceDtos.WorkspaceDto> recentWorkspaces) { this.recentWorkspaces = recentWorkspaces; }
        public List<AuthDtos.DeviceDto> getDevices() { return devices; }
        public void setDevices(List<AuthDtos.DeviceDto> devices) { this.devices = devices; }
        public UserSessionDto getLatestRecoverableSession() { return latestRecoverableSession; }
        public void setLatestRecoverableSession(UserSessionDto latestRecoverableSession) { this.latestRecoverableSession = latestRecoverableSession; }
    }
}
