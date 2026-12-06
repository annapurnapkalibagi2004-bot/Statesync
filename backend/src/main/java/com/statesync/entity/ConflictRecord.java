package com.statesync.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "conflict_records")
public class ConflictRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workspace_id", nullable = false)
    private Workspace workspace;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_device_id")
    private Device sourceDevice;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_device_id")
    private Device targetDevice;

    @Column(name = "client_version", nullable = false)
    private Long clientVersion;

    @Column(name = "server_version", nullable = false)
    private Long serverVersion;

    @Column(name = "client_state_json", nullable = false, columnDefinition = "LONGTEXT")
    private String clientStateJson;

    @Column(name = "server_state_json", nullable = false, columnDefinition = "LONGTEXT")
    private String serverStateJson;

    @Column(name = "diff_summary_json", columnDefinition = "TEXT")
    private String diffSummaryJson;

    @Column(name = "resolution_status", nullable = false, length = 30)
    private String resolutionStatus = "PENDING";

    @Column(name = "resolution_choice", length = 40)
    private String resolutionChoice;

    @Column(name = "resolved_state_json", columnDefinition = "LONGTEXT")
    private String resolvedStateJson;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by_user_id")
    private User resolvedByUser;

    @Column(name = "detected_at", nullable = false, updatable = false)
    private Instant detectedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @PrePersist
    protected void onCreate() {
        this.detectedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Workspace getWorkspace() { return workspace; }
    public void setWorkspace(Workspace workspace) { this.workspace = workspace; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Device getSourceDevice() { return sourceDevice; }
    public void setSourceDevice(Device sourceDevice) { this.sourceDevice = sourceDevice; }

    public Device getTargetDevice() { return targetDevice; }
    public void setTargetDevice(Device targetDevice) { this.targetDevice = targetDevice; }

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

    public User getResolvedByUser() { return resolvedByUser; }
    public void setResolvedByUser(User resolvedByUser) { this.resolvedByUser = resolvedByUser; }

    public Instant getDetectedAt() { return detectedAt; }
    public void setDetectedAt(Instant detectedAt) { this.detectedAt = detectedAt; }

    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
}
