package com.statesync.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "sync_history")
public class SyncHistory {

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
    @JoinColumn(name = "device_id")
    private Device device;

    @Column(name = "sync_type", nullable = false, length = 40)
    private String syncType = "AUTO_SYNC";

    @Column(name = "sync_status", nullable = false, length = 30)
    private String syncStatus = "SYNCED";

    @Column(name = "client_version", nullable = false)
    private Long clientVersion;

    @Column(name = "server_version", nullable = false)
    private Long serverVersion;

    @Column(name = "items_synced", nullable = false)
    private Integer itemsSynced = 1;

    @Column(length = 500)
    private String details;

    @Column(name = "synced_at", nullable = false, updatable = false)
    private Instant syncedAt;

    @PrePersist
    protected void onCreate() {
        this.syncedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Workspace getWorkspace() { return workspace; }
    public void setWorkspace(Workspace workspace) { this.workspace = workspace; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Device getDevice() { return device; }
    public void setDevice(Device device) { this.device = device; }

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
