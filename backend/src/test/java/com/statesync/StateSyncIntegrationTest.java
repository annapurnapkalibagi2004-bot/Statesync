package com.statesync;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.statesync.dto.AuthDtos;
import com.statesync.dto.ConflictDtos;
import com.statesync.dto.HistoryDtos;
import com.statesync.dto.StateDtos;
import com.statesync.dto.WorkspaceDtos;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class StateSyncIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String registerAndGetToken(String username, String email, String deviceId, String deviceName) throws Exception {
        AuthDtos.RegisterRequest req = new AuthDtos.RegisterRequest();
        req.setUsername(username);
        req.setEmail(email);
        req.setPassword("Password123!");
        req.setFullName(username + " Full");
        req.setDeviceIdentifier(deviceId);
        req.setDeviceName(deviceName);

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private String loginAndGetToken(String email, String deviceId, String deviceName) throws Exception {
        AuthDtos.LoginRequest req = new AuthDtos.LoginRequest();
        req.setEmailOrUsername(email);
        req.setPassword("Password123!");
        req.setDeviceIdentifier(deviceId);
        req.setDeviceName(deviceName);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void testCrossDeviceRecoveryOfflineSyncConflictResolutionVersionRestoreAndIsolation() throws Exception {
        String tokenUserADeviceA = registerAndGetToken("alice_sync", "alice@statesync.test", "device-a-1", "Device A Chrome");
        String tokenUserB = registerAndGetToken("bob_isolated", "bob@statesync.test", "device-b-1", "Bob Laptop");

        // Profile & settings check
        AuthDtos.UpdateProfileRequest profileReq = new AuthDtos.UpdateProfileRequest();
        profileReq.setFullName("Alice Updated");
        profileReq.setAutoSyncEnabled(true);
        profileReq.setSyncIntervalSeconds(4);
        profileReq.setPreferredConflictStrategy("PROMPT");

        mockMvc.perform(put("/api/auth/profile")
                        .header("Authorization", "Bearer " + tokenUserADeviceA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(profileReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Alice Updated"))
                .andExpect(jsonPath("$.syncIntervalSeconds").value(4));

        // Create workspace
        WorkspaceDtos.CreateWorkspaceRequest wsReq = new WorkspaceDtos.CreateWorkspaceRequest();
        wsReq.setTitle("Cross-Device Architecture Plan");
        wsReq.setDescription("Testing full state sync and recovery");
        wsReq.setCategory("Engineering");
        wsReq.setWorkflowStage("PLANNING");
        wsReq.setDeviceIdentifier("device-a-1");

        MvcResult wsRes = mockMvc.perform(post("/api/workspaces")
                        .header("Authorization", "Bearer " + tokenUserADeviceA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(wsReq)))
                .andExpect(status().isCreated())
                .andReturn();

        long workspaceId = objectMapper.readTree(wsRes.getResponse().getContentAsString()).get("id").asLong();

        // Update workspace metadata (PUT /api/workspaces/{id})
        WorkspaceDtos.UpdateWorkspaceRequest updateWsReq = new WorkspaceDtos.UpdateWorkspaceRequest();
        updateWsReq.setTitle("Cross-Device Architecture Blueprint");
        updateWsReq.setCategory("Product");

        mockMvc.perform(put("/api/workspaces/" + workspaceId)
                        .header("Authorization", "Bearer " + tokenUserADeviceA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateWsReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Cross-Device Architecture Blueprint"));

        // Cross-user isolation checks (User B -> 403 Forbidden)
        mockMvc.perform(get("/api/workspaces/" + workspaceId)
                        .header("Authorization", "Bearer " + tokenUserB))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/states/" + workspaceId)
                        .header("Authorization", "Bearer " + tokenUserB))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/workspaces/" + workspaceId)
                        .header("Authorization", "Bearer " + tokenUserB))
                .andExpect(status().isForbidden());

        // Save state v2 via POST /api/states/save
        StateDtos.SaveStateRequest saveV2 = new StateDtos.SaveStateRequest();
        saveV2.setWorkspaceId(workspaceId);
        saveV2.setDeviceIdentifier("device-a-1");
        saveV2.setDeviceName("Device A Chrome");
        saveV2.setCurrentRoute("/workspaces/" + workspaceId + "/edit");
        saveV2.setSelectedComponent("comp-calc");
        saveV2.setScrollY(320);
        saveV2.setWorkflowStage("IMPLEMENTATION");
        saveV2.setFormValuesJson("{\"owner\":\"Alice\",\"budget\":\"12000\"}");
        saveV2.setNotesContent("Device A live notes before offline.");
        saveV2.setTempCalculationsJson("{\"baseAmount\":1000,\"taxRate\":10,\"discount\":50,\"estimatedTotal\":1050}");
        saveV2.setBaseVersion(1L);
        saveV2.setChangeSummary("Moved to IMPLEMENTATION on Device A");

        mockMvc.perform(post("/api/states/save")
                        .header("Authorization", "Bearer " + tokenUserADeviceA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(saveV2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stateVersion").value(2))
                .andExpect(jsonPath("$.scrollY").value(320));

        // Login from Device B and restore workspace
        String tokenUserADeviceB = loginAndGetToken("alice@statesync.test", "device-a-2", "Device B Edge");

        mockMvc.perform(get("/api/states/" + workspaceId + "/restore")
                        .header("Authorization", "Bearer " + tokenUserADeviceB)
                        .header("X-Device-Id", "device-a-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Your previous session has been restored. Continue where you left off."))
                .andExpect(jsonPath("$.state.stateVersion").value(2))
                .andExpect(jsonPath("$.state.selectedComponent").value("comp-calc"))
                .andExpect(jsonPath("$.state.scrollY").value(320));

        // Device B syncs v3 via PUT /api/states/{workspaceId}
        StateDtos.SaveStateRequest saveV3FromDeviceB = new StateDtos.SaveStateRequest();
        saveV3FromDeviceB.setDeviceIdentifier("device-a-2");
        saveV3FromDeviceB.setDeviceName("Device B Edge");
        saveV3FromDeviceB.setWorkflowStage("REVIEW");
        saveV3FromDeviceB.setNotesContent("Updated from Device B while Device A offline.");
        saveV3FromDeviceB.setBaseVersion(2L);

        mockMvc.perform(put("/api/states/" + workspaceId)
                        .header("Authorization", "Bearer " + tokenUserADeviceB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(saveV3FromDeviceB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stateVersion").value(3));

        // Direct save with stale baseVersion returns 409 Conflict
        StateDtos.SaveStateRequest staleDirectSave = new StateDtos.SaveStateRequest();
        staleDirectSave.setWorkspaceId(workspaceId);
        staleDirectSave.setDeviceIdentifier("device-a-1");
        staleDirectSave.setWorkflowStage("IMPLEMENTATION");
        staleDirectSave.setNotesContent("Stale direct save");
        staleDirectSave.setBaseVersion(2L);

        MvcResult directConflictRes = mockMvc.perform(post("/api/states/save")
                        .header("Authorization", "Bearer " + tokenUserADeviceA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(staleDirectSave)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.conflictId").isNumber())
                .andReturn();

        long directConflictId = objectMapper.readTree(directConflictRes.getResponse().getContentAsString()).get("conflictId").asLong();

        // Resolve first conflict via KEEP_SERVER -> v4
        ConflictDtos.ResolveConflictRequest keepServerReq = new ConflictDtos.ResolveConflictRequest();
        keepServerReq.setConflictId(directConflictId);
        keepServerReq.setResolutionChoice("KEEP_SERVER");
        keepServerReq.setDeviceIdentifier("device-a-2");

        mockMvc.perform(post("/api/conflicts/resolve")
                        .header("Authorization", "Bearer " + tokenUserADeviceB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(keepServerReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stateVersion").value(4));

        // Offline queue flush with stale baseVersion=2 -> creates conflict #2
        StateDtos.SaveStateRequest offlineEditFromA = new StateDtos.SaveStateRequest();
        offlineEditFromA.setWorkspaceId(workspaceId);
        offlineEditFromA.setDeviceIdentifier("device-a-1");
        offlineEditFromA.setDeviceName("Device A Chrome");
        offlineEditFromA.setWorkflowStage("IMPLEMENTATION");
        offlineEditFromA.setNotesContent("Offline edit made on Device A.");
        offlineEditFromA.setBaseVersion(2L);

        StateDtos.OfflineQueueSyncRequest queueReq = new StateDtos.OfflineQueueSyncRequest();
        queueReq.setDeviceIdentifier("device-a-1");
        queueReq.setOperations(List.of(offlineEditFromA));

        MvcResult queueRes = mockMvc.perform(post("/api/sync/offline-queue")
                        .header("Authorization", "Bearer " + tokenUserADeviceA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(queueReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conflictCount").value(1))
                .andReturn();

        long queueConflictId = objectMapper.readTree(queueRes.getResponse().getContentAsString())
                .get("conflictIds").get(0).asLong();

        // Resolve via MANUAL_MERGE -> v5
        StateDtos.SaveStateRequest mergedPayload = new StateDtos.SaveStateRequest();
        mergedPayload.setWorkspaceId(workspaceId);
        mergedPayload.setWorkflowStage("REVIEW");
        mergedPayload.setNotesContent("Merged Device A + Device B notes cleanly.");
        mergedPayload.setSelectedComponent("comp-notes");

        ConflictDtos.ResolveConflictRequest resolveReq = new ConflictDtos.ResolveConflictRequest();
        resolveReq.setConflictId(queueConflictId);
        resolveReq.setResolutionChoice("MANUAL_MERGE");
        resolveReq.setMergedState(mergedPayload);
        resolveReq.setDeviceIdentifier("device-a-1");

        mockMvc.perform(post("/api/conflicts/resolve")
                        .header("Authorization", "Bearer " + tokenUserADeviceA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resolveReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stateVersion").value(5))
                .andExpect(jsonPath("$.notesContent").value("Merged Device A + Device B notes cleanly."));

        // Version history & restore v2 -> v6
        MvcResult versionsRes = mockMvc.perform(get("/api/versions/" + workspaceId)
                        .header("Authorization", "Bearer " + tokenUserADeviceA))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode versionsArray = objectMapper.readTree(versionsRes.getResponse().getContentAsString());
        assertThat(versionsArray.size()).isGreaterThanOrEqualTo(5);

        long v2Id = -1;
        for (JsonNode node : versionsArray) {
            if (node.get("versionNumber").asLong() == 2L) {
                v2Id = node.get("id").asLong();
                break;
            }
        }
        assertThat(v2Id).isPositive();

        // GET single version
        mockMvc.perform(get("/api/versions/" + workspaceId + "/" + v2Id)
                        .header("Authorization", "Bearer " + tokenUserADeviceA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versionNumber").value(2));

        HistoryDtos.RestoreVersionRequest restoreVerReq = new HistoryDtos.RestoreVersionRequest();
        restoreVerReq.setWorkspaceId(workspaceId);
        restoreVerReq.setVersionId(v2Id);
        restoreVerReq.setDeviceIdentifier("device-a-1");

        mockMvc.perform(post("/api/versions/restore")
                        .header("Authorization", "Bearer " + tokenUserADeviceA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(restoreVerReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stateVersion").value(6))
                .andExpect(jsonPath("$.notesContent").value("Device A live notes before offline."));

        // Verify sync status, sync history, dashboard summary, sessions, devices, and activity endpoints
        mockMvc.perform(get("/api/sync/status").header("Authorization", "Bearer " + tokenUserADeviceA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SYNCED"))
                .andExpect(jsonPath("$.pendingConflicts").value(0));

        mockMvc.perform(get("/api/sync/history").header("Authorization", "Bearer " + tokenUserADeviceA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/dashboard/summary").header("Authorization", "Bearer " + tokenUserADeviceA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalWorkspaces").value(1));

        mockMvc.perform(get("/api/auth/devices").header("Authorization", "Bearer " + tokenUserADeviceA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/auth/sessions").header("Authorization", "Bearer " + tokenUserADeviceA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/activity").header("Authorization", "Bearer " + tokenUserADeviceA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        // Logout & Delete workspace
        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + tokenUserADeviceA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of())))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/workspaces/" + workspaceId)
                        .header("Authorization", "Bearer " + tokenUserADeviceB))
                .andExpect(status().isOk());
    }
}
