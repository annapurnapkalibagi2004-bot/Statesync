package com.statesync.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "user_sessions")
public class UserSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id")
    private Device device;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workspace_id")
    private Workspace workspace;

    @Column(name = "session_token_id", nullable = false, unique = true, length = 128)
    private String sessionTokenId;

    @Column(name = "last_route", nullable = false, length = 255)
    private String lastRoute = "/dashboard";

    @Column(name = "session_status", nullable = false, length = 30)
    private String sessionStatus = "ACTIVE";

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt;

    @Column(name = "last_heartbeat_at", nullable = false)
    private Instant lastHeartbeatAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(name = "restored_from_session_id")
    private Long restoredFromSessionId;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.startedAt = now;
        this.lastHeartbeatAt = now;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Device getDevice() { return device; }
    public void setDevice(Device device) { this.device = device; }

    public Workspace getWorkspace() { return workspace; }
    public void setWorkspace(Workspace workspace) { this.workspace = workspace; }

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

    public Long getRestoredFromSessionId() { return restoredFromSessionId; }
    public void setRestoredFromSessionId(Long restoredFromSessionId) { this.restoredFromSessionId = restoredFromSessionId; }
}
