package com.statesync.config;

import com.statesync.entity.*;
import com.statesync.repository.*;
import com.statesync.synchronization.StateDiffEngine;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
@Profile("local")
public class LocalSeedRunner implements CommandLineRunner {

    private final UserRepository userRepository;
    private final DeviceRepository deviceRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceStateRepository workspaceStateRepository;
    private final StateVersionRepository stateVersionRepository;
    private final SyncHistoryRepository syncHistoryRepository;
    private final UserSessionRepository userSessionRepository;
    private final ActivityLogRepository activityLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final StateDiffEngine stateDiffEngine;

    public LocalSeedRunner(UserRepository userRepository,
                           DeviceRepository deviceRepository,
                           WorkspaceRepository workspaceRepository,
                           WorkspaceStateRepository workspaceStateRepository,
                           StateVersionRepository stateVersionRepository,
                           SyncHistoryRepository syncHistoryRepository,
                           UserSessionRepository userSessionRepository,
                           ActivityLogRepository activityLogRepository,
                           PasswordEncoder passwordEncoder,
                           StateDiffEngine stateDiffEngine) {
        this.userRepository = userRepository;
        this.deviceRepository = deviceRepository;
        this.workspaceRepository = workspaceRepository;
        this.workspaceStateRepository = workspaceStateRepository;
        this.stateVersionRepository = stateVersionRepository;
        this.syncHistoryRepository = syncHistoryRepository;
        this.userSessionRepository = userSessionRepository;
        this.activityLogRepository = activityLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.stateDiffEngine = stateDiffEngine;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.existsByEmail("demo@statesync.dev")) {
            return;
        }

        User demo = new User();
        demo.setUsername("demo_user");
        demo.setEmail("demo@statesync.dev");
        demo.setPasswordHash(passwordEncoder.encode("Password123!"));
        demo.setFullName("Rishi Sharma");
        demo = userRepository.save(demo);

        User alex = new User();
        alex.setUsername("alex_dev");
        alex.setEmail("alex@statesync.dev");
        alex.setPasswordHash(passwordEncoder.encode("Password123!"));
        alex.setFullName("Alex Rivera");
        alex = userRepository.save(alex);

        Device laptop = new Device();
        laptop.setUser(demo);
        laptop.setDeviceIdentifier("dev-laptop-chrome-01");
        laptop.setDeviceName("Work Laptop (Chrome)");
        laptop.setDeviceType("DESKTOP");
        laptop.setBrowserInfo("Google Chrome");
        laptop.setOsInfo("Windows 11");
        laptop.setLastSeenAt(Instant.now().minus(15, ChronoUnit.MINUTES));
        laptop = deviceRepository.save(laptop);

        Device tablet = new Device();
        tablet.setUser(demo);
        tablet.setDeviceIdentifier("dev-tablet-edge-02");
        tablet.setDeviceName("Surface Tablet (Edge)");
        tablet.setDeviceType("TABLET");
        tablet.setBrowserInfo("Microsoft Edge");
        tablet.setOsInfo("Windows 11");
        tablet.setLastSeenAt(Instant.now().minus(2, ChronoUnit.HOURS));
        tablet = deviceRepository.save(tablet);

        Workspace ws1 = new Workspace();
        ws1.setUser(demo);
        ws1.setTitle("Q4 Cloud Migration Blueprint");
        ws1.setDescription("Cross-device architecture planning, cost estimation, and task tracker.");
        ws1.setCategory("Engineering");
        ws1.setWorkflowStage("IMPLEMENTATION");
        ws1.setCurrentVersion(2L);
        ws1.setLastSyncedAt(Instant.now().minus(15, ChronoUnit.MINUTES));
        ws1 = workspaceRepository.save(ws1);

        WorkspaceState st1 = new WorkspaceState();
        st1.setWorkspace(ws1);
        st1.setUser(demo);
        st1.setDevice(laptop);
        st1.setCurrentRoute("/workspaces/" + ws1.getId() + "/edit");
        st1.setSelectedComponent("comp-calc");
        st1.setScrollX(0);
        st1.setScrollY(180);
        st1.setWorkflowStage("IMPLEMENTATION");
        st1.setFormValuesJson("{\"projectLead\":\"Rishi Sharma\",\"targetMilestone\":\"Multi-Region Failover\",\"priorityLevel\":\"HIGH\"}");
        st1.setComponentsJson("[{\"id\":\"comp-tasks\",\"type\":\"TASK_BOARD\",\"title\":\"Migration Milestones\",\"w\":6},{\"id\":\"comp-calc\",\"type\":\"CALCULATOR\",\"title\":\"Cloud Cost Estimator\",\"w\":6},{\"id\":\"comp-notes\",\"type\":\"NOTES\",\"title\":\"Architecture Notes\",\"w\":12}]");
        st1.setTasksJson("[{\"id\":\"t1\",\"title\":\"Configure MySQL 8 Read Replica\",\"done\":true,\"priority\":\"HIGH\"},{\"id\":\"t2\",\"title\":\"Enable JWT Refresh Rotation\",\"done\":false,\"priority\":\"HIGH\"},{\"id\":\"t3\",\"title\":\"Load Test WebSocket Sync\",\"done\":false,\"priority\":\"MEDIUM\"}]");
        st1.setNotesContent("Primary DB runs on MySQL 8.0. Remember to keep IndexedDB queue flush order FIFO on reconnect.");
        st1.setTempCalculationsJson("{\"baseAmount\":4200,\"taxRate\":15,\"discount\":300,\"estimatedTotal\":4530}");
        st1.setStateVersion(2L);
        st1.setIsDirty(false);
        st1.setLastActiveAt(Instant.now().minus(15, ChronoUnit.MINUTES));
        st1 = workspaceStateRepository.save(st1);

        StateVersion v1 = new StateVersion();
        v1.setWorkspace(ws1);
        v1.setUser(demo);
        v1.setDevice(laptop);
        v1.setVersionNumber(1L);
        v1.setWorkflowStage("PLANNING");
        v1.setChangeSummary("Initial workspace blueprint created");
        v1.setSnapshotJson("{\"workspaceId\":" + ws1.getId() + ",\"workflowStage\":\"PLANNING\",\"selectedComponent\":\"comp-tasks\",\"scrollY\":0,\"notesContent\":\"Initial migration outline.\",\"tempCalculationsJson\":\"{\\\"baseAmount\\\":3800,\\\"taxRate\\\":10,\\\"discount\\\":100,\\\"estimatedTotal\\\":4080}\"}");
        stateVersionRepository.save(v1);

        StateVersion v2 = new StateVersion();
        v2.setWorkspace(ws1);
        v2.setUser(demo);
        v2.setDevice(laptop);
        v2.setVersionNumber(2L);
        v2.setWorkflowStage("IMPLEMENTATION");
        v2.setChangeSummary("Updated cost estimator & moved to IMPLEMENTATION");
        v2.setSnapshotJson(stateDiffEngine.buildStateSnapshotJson(st1));
        stateVersionRepository.save(v2);

        Workspace ws2 = new Workspace();
        ws2.setUser(demo);
        ws2.setTitle("Product Launch Campaign");
        ws2.setDescription("Marketing deliverables, budget calculator, and review checklist.");
        ws2.setCategory("Marketing");
        ws2.setWorkflowStage("REVIEW");
        ws2.setCurrentVersion(1L);
        ws2.setLastSyncedAt(Instant.now().minus(3, ChronoUnit.HOURS));
        ws2 = workspaceRepository.save(ws2);

        WorkspaceState st2 = new WorkspaceState();
        st2.setWorkspace(ws2);
        st2.setUser(demo);
        st2.setDevice(tablet);
        st2.setCurrentRoute("/workspaces/" + ws2.getId() + "/edit");
        st2.setSelectedComponent("comp-tasks");
        st2.setWorkflowStage("REVIEW");
        st2.setFormValuesJson("{\"projectLead\":\"Rishi Sharma\",\"targetMilestone\":\"Product Hunt Launch\",\"priorityLevel\":\"MEDIUM\"}");
        st2.setComponentsJson("[{\"id\":\"comp-tasks\",\"type\":\"TASK_BOARD\",\"title\":\"Launch Checklist\",\"w\":6},{\"id\":\"comp-calc\",\"type\":\"CALCULATOR\",\"title\":\"Campaign Budget\",\"w\":6},{\"id\":\"comp-notes\",\"type\":\"NOTES\",\"title\":\"Press Kit Notes\",\"w\":12}]");
        st2.setTasksJson("[{\"id\":\"lt1\",\"title\":\"Finalize demo video\",\"done\":true,\"priority\":\"HIGH\"},{\"id\":\"lt2\",\"title\":\"Publish API docs\",\"done\":false,\"priority\":\"MEDIUM\"}]");
        st2.setNotesContent("Highlight zero-data-loss offline editing and instant cross-device resume.");
        st2.setTempCalculationsJson("{\"baseAmount\":2500,\"taxRate\":8,\"discount\":0,\"estimatedTotal\":2700}");
        st2.setStateVersion(1L);
        st2.setIsDirty(false);
        st2.setLastActiveAt(Instant.now().minus(3, ChronoUnit.HOURS));
        st2 = workspaceStateRepository.save(st2);

        StateVersion ws2v1 = new StateVersion();
        ws2v1.setWorkspace(ws2);
        ws2v1.setUser(demo);
        ws2v1.setDevice(tablet);
        ws2v1.setVersionNumber(1L);
        ws2v1.setWorkflowStage("REVIEW");
        ws2v1.setChangeSummary("Initial campaign setup");
        ws2v1.setSnapshotJson(stateDiffEngine.buildStateSnapshotJson(st2));
        stateVersionRepository.save(ws2v1);

        Workspace wsAlex = new Workspace();
        wsAlex.setUser(alex);
        wsAlex.setTitle("Alex Private Security Audit");
        wsAlex.setDescription("Isolated workspace owned by Alex.");
        wsAlex.setCategory("Engineering");
        wsAlex.setWorkflowStage("PLANNING");
        wsAlex.setCurrentVersion(1L);
        wsAlex = workspaceRepository.save(wsAlex);

        SyncHistory sh1 = new SyncHistory();
        sh1.setWorkspace(ws1);
        sh1.setUser(demo);
        sh1.setDevice(laptop);
        sh1.setSyncType("AUTO_SYNC");
        sh1.setSyncStatus("SYNCED");
        sh1.setClientVersion(1L);
        sh1.setServerVersion(2L);
        sh1.setItemsSynced(1);
        sh1.setDetails("Captured scroll position, cost calculation, and workflow stage transition");
        syncHistoryRepository.save(sh1);

        UserSession sess = new UserSession();
        sess.setUser(demo);
        sess.setDevice(laptop);
        sess.setWorkspace(ws1);
        sess.setSessionTokenId("seed-session-laptop-01");
        sess.setLastRoute("/workspaces/" + ws1.getId() + "/edit");
        sess.setSessionStatus("SUSPENDED");
        sess.setLastHeartbeatAt(Instant.now().minus(15, ChronoUnit.MINUTES));
        userSessionRepository.save(sess);

        ActivityLog log = new ActivityLog();
        log.setUser(demo);
        log.setWorkspace(ws1);
        log.setDevice(laptop);
        log.setActionType("STATE_SYNCED");
        log.setDescription("Auto-saved workspace state v2 on Work Laptop (Chrome)");
        activityLogRepository.save(log);
    }
}
