package com.statesync.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public class WorkspaceDtos {

    public static class CreateWorkspaceRequest {
        @NotBlank(message = "Workspace title is required")
        @Size(max = 160)
        private String title;

        private String description;
        private String category = "General";
        private String workflowStage = "PLANNING";
        private String layoutConfig;
        private String deviceIdentifier;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getWorkflowStage() { return workflowStage; }
        public void setWorkflowStage(String workflowStage) { this.workflowStage = workflowStage; }
        public String getLayoutConfig() { return layoutConfig; }
        public void setLayoutConfig(String layoutConfig) { this.layoutConfig = layoutConfig; }
        public String getDeviceIdentifier() { return deviceIdentifier; }
        public void setDeviceIdentifier(String deviceIdentifier) { this.deviceIdentifier = deviceIdentifier; }
    }

    public static class UpdateWorkspaceRequest {
        @Size(max = 160)
        private String title;
        private String description;
        private String category;
        private String workflowStage;
        private String status;
        private String layoutConfig;
        private Boolean isArchived;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getWorkflowStage() { return workflowStage; }
        public void setWorkflowStage(String workflowStage) { this.workflowStage = workflowStage; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getLayoutConfig() { return layoutConfig; }
        public void setLayoutConfig(String layoutConfig) { this.layoutConfig = layoutConfig; }
        public Boolean getIsArchived() { return isArchived; }
        public void setIsArchived(Boolean isArchived) { this.isArchived = isArchived; }
    }

    public static class WorkspaceDto {
        private Long id;
        private Long userId;
        private String title;
        private String description;
        private String category;
        private String workflowStage;
        private String status;
        private String layoutConfig;
        private Boolean isArchived;
        private Long currentVersion;
        private Instant lastSyncedAt;
        private Instant createdAt;
        private Instant updatedAt;
        private String lastDeviceName;
        private Boolean hasUnsavedChanges;
        private String lastRoute;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getWorkflowStage() { return workflowStage; }
        public void setWorkflowStage(String workflowStage) { this.workflowStage = workflowStage; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getLayoutConfig() { return layoutConfig; }
        public void setLayoutConfig(String layoutConfig) { this.layoutConfig = layoutConfig; }
        public Boolean getIsArchived() { return isArchived; }
        public void setIsArchived(Boolean isArchived) { this.isArchived = isArchived; }
        public Long getCurrentVersion() { return currentVersion; }
        public void setCurrentVersion(Long currentVersion) { this.currentVersion = currentVersion; }
        public Instant getLastSyncedAt() { return lastSyncedAt; }
        public void setLastSyncedAt(Instant lastSyncedAt) { this.lastSyncedAt = lastSyncedAt; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
        public Instant getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
        public String getLastDeviceName() { return lastDeviceName; }
        public void setLastDeviceName(String lastDeviceName) { this.lastDeviceName = lastDeviceName; }
        public Boolean getHasUnsavedChanges() { return hasUnsavedChanges; }
        public void setHasUnsavedChanges(Boolean hasUnsavedChanges) { this.hasUnsavedChanges = hasUnsavedChanges; }
        public String getLastRoute() { return lastRoute; }
        public void setLastRoute(String lastRoute) { this.lastRoute = lastRoute; }
    }
}
