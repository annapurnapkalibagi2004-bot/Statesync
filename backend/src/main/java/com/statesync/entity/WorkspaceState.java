package com.statesync.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "workspace_states", uniqueConstraints = {
        @UniqueConstraint(name = "uk_workspace_states_workspace", columnNames = {"workspace_id"})
})
public class WorkspaceState {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workspace_id", nullable = false, unique = true)
    private Workspace workspace;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id")
    private Device device;

    @Column(name = "current_route", nullable = false, length = 255)
    private String currentRoute = "/workspaces";

    @Column(name = "selected_component", length = 120)
    private String selectedComponent;

    @Column(name = "scroll_x", nullable = false)
    private Integer scrollX = 0;

    @Column(name = "scroll_y", nullable = false)
    private Integer scrollY = 0;

    @Column(name = "form_values_json", columnDefinition = "TEXT")
    private String formValuesJson;

    @Column(name = "unsaved_changes_json", columnDefinition = "TEXT")
    private String unsavedChangesJson;

    @Column(name = "components_json", columnDefinition = "TEXT")
    private String componentsJson;

    @Column(name = "tasks_json", columnDefinition = "TEXT")
    private String tasksJson;

    @Column(name = "notes_content", columnDefinition = "LONGTEXT")
    private String notesContent;

    @Column(name = "temp_calculations_json", columnDefinition = "TEXT")
    private String tempCalculationsJson;

    @Column(name = "workflow_stage", nullable = false, length = 60)
    private String workflowStage = "PLANNING";

    @Column(name = "is_dirty", nullable = false)
    private Boolean isDirty = false;

    @Column(name = "state_version", nullable = false)
    private Long stateVersion = 1L;

    @Column(name = "last_active_at", nullable = false)
    private Instant lastActiveAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.lastActiveAt == null) {
            this.lastActiveAt = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Workspace getWorkspace() { return workspace; }
    public void setWorkspace(Workspace workspace) { this.workspace = workspace; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Device getDevice() { return device; }
    public void setDevice(Device device) { this.device = device; }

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

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
