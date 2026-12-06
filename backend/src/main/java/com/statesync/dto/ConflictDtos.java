package com.statesync.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public class ConflictDtos {

    public static class ConflictDto {
        private Long id;
        private Long workspaceId;
        private String workspaceTitle;
        private String sourceDeviceName;
        private String targetDeviceName;
        private Long clientVersion;
        private Long serverVersion;
        private String clientStateJson;
        private String serverStateJson;
        private String diffSummaryJson;
        private String resolutionStatus;
        private String resolutionChoice;
        private String resolvedStateJson;
        private Instant detectedAt;
        private Instant resolvedAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getWorkspaceId() { return workspaceId; }
        public void setWorkspaceId(Long workspaceId) { this.workspaceId = workspaceId; }
        public String getWorkspaceTitle() { return workspaceTitle; }
        public void setWorkspaceTitle(String workspaceTitle) { this.workspaceTitle = workspaceTitle; }
        public String getSourceDeviceName() { return sourceDeviceName; }
        public void setSourceDeviceName(String sourceDeviceName) { this.sourceDeviceName = sourceDeviceName; }
        public String getTargetDeviceName() { return targetDeviceName; }
        public void setTargetDeviceName(String targetDeviceName) { this.targetDeviceName = targetDeviceName; }
        public Long getClientVersion() { return clientVersion; }
        public void setClientVersion(Long clientVersion) { this.clientVersion = clientVersion; }
        public Long getServerVersion() { return serverVersion; }
        public void setServerVersion(Long serverVersion) { this.serverVersion = serverVersion; }
        public String getClientStateJson() { return clientStateJson; }
        public void setClientStateJson(String clientStateJson) { this.clientStateJson = clientStateJson; }
        public String getServerStateJson() { return serverStateJson; }
        public void setServerStateJson(String serverStateJson) { this.serverStateJson = serverStateJson; }
        public String getDiffSummaryJson() { return diffSummaryJson; }
        public void setDiffSummaryJson(String diffSummaryJson) { this.diffSummaryJson = diffSummaryJson; }
        public String getResolutionStatus() { return resolutionStatus; }
        public void setResolutionStatus(String resolutionStatus) { this.resolutionStatus = resolutionStatus; }
        public String getResolutionChoice() { return resolutionChoice; }
        public void setResolutionChoice(String resolutionChoice) { this.resolutionChoice = resolutionChoice; }
        public String getResolvedStateJson() { return resolvedStateJson; }
        public void setResolvedStateJson(String resolvedStateJson) { this.resolvedStateJson = resolvedStateJson; }
        public Instant getDetectedAt() { return detectedAt; }
        public void setDetectedAt(Instant detectedAt) { this.detectedAt = detectedAt; }
        public Instant getResolvedAt() { return resolvedAt; }
        public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
    }

    public static class ResolveConflictRequest {
        @NotNull(message = "conflictId is required")
        private Long conflictId;

        @NotBlank(message = "resolutionChoice is required")
        private String resolutionChoice; // KEEP_SERVER | USE_CLIENT | MANUAL_MERGE | RESTORE_VERSION

        private StateDtos.SaveStateRequest mergedState;
        private Long restoreVersionNumber;
        private String deviceIdentifier;

        public Long getConflictId() { return conflictId; }
        public void setConflictId(Long conflictId) { this.conflictId = conflictId; }
        public String getResolutionChoice() { return resolutionChoice; }
        public void setResolutionChoice(String resolutionChoice) { this.resolutionChoice = resolutionChoice; }
        public StateDtos.SaveStateRequest getMergedState() { return mergedState; }
        public void setMergedState(StateDtos.SaveStateRequest mergedState) { this.mergedState = mergedState; }
        public Long getRestoreVersionNumber() { return restoreVersionNumber; }
        public void setRestoreVersionNumber(Long restoreVersionNumber) { this.restoreVersionNumber = restoreVersionNumber; }
        public String getDeviceIdentifier() { return deviceIdentifier; }
        public void setDeviceIdentifier(String deviceIdentifier) { this.deviceIdentifier = deviceIdentifier; }
    }
}
