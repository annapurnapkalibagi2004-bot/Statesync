package com.statesync.synchronization;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.statesync.dto.StateDtos;
import com.statesync.entity.WorkspaceState;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class StateDiffEngine {

    private final ObjectMapper objectMapper;

    public StateDiffEngine(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String buildStateSnapshotJson(WorkspaceState state) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("workspaceId", state.getWorkspace().getId());
        snapshot.put("currentRoute", state.getCurrentRoute());
        snapshot.put("selectedComponent", state.getSelectedComponent());
        snapshot.put("scrollX", state.getScrollX());
        snapshot.put("scrollY", state.getScrollY());
        snapshot.put("workflowStage", state.getWorkflowStage());
        snapshot.put("formValuesJson", state.getFormValuesJson());
        snapshot.put("unsavedChangesJson", state.getUnsavedChangesJson());
        snapshot.put("componentsJson", state.getComponentsJson());
        snapshot.put("tasksJson", state.getTasksJson());
        snapshot.put("notesContent", state.getNotesContent());
        snapshot.put("tempCalculationsJson", state.getTempCalculationsJson());
        snapshot.put("stateVersion", state.getStateVersion());
        snapshot.put("lastActiveAt", state.getLastActiveAt() != null ? state.getLastActiveAt().toString() : null);
        return toJson(snapshot);
    }

    public String buildClientRequestJson(StateDtos.SaveStateRequest req) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("workspaceId", req.getWorkspaceId());
        snapshot.put("currentRoute", req.getCurrentRoute());
        snapshot.put("selectedComponent", req.getSelectedComponent());
        snapshot.put("scrollX", req.getScrollX());
        snapshot.put("scrollY", req.getScrollY());
        snapshot.put("workflowStage", req.getWorkflowStage());
        snapshot.put("formValuesJson", req.getFormValuesJson());
        snapshot.put("unsavedChangesJson", req.getUnsavedChangesJson());
        snapshot.put("componentsJson", req.getComponentsJson());
        snapshot.put("tasksJson", req.getTasksJson());
        snapshot.put("notesContent", req.getNotesContent());
        snapshot.put("tempCalculationsJson", req.getTempCalculationsJson());
        snapshot.put("baseVersion", req.getBaseVersion());
        return toJson(snapshot);
    }

    public String computeDiffSummaryJson(WorkspaceState serverState, StateDtos.SaveStateRequest clientReq) {
        List<Map<String, Object>> diffs = new ArrayList<>();
        compareField(diffs, "workflowStage", serverState.getWorkflowStage(), clientReq.getWorkflowStage());
        compareField(diffs, "selectedComponent", serverState.getSelectedComponent(), clientReq.getSelectedComponent());
        compareField(diffs, "currentRoute", serverState.getCurrentRoute(), clientReq.getCurrentRoute());
        compareField(diffs, "scrollY", String.valueOf(serverState.getScrollY()), String.valueOf(clientReq.getScrollY()));
        compareField(diffs, "notesContent", serverState.getNotesContent(), clientReq.getNotesContent());
        compareField(diffs, "formValuesJson", serverState.getFormValuesJson(), clientReq.getFormValuesJson());
        compareField(diffs, "tasksJson", serverState.getTasksJson(), clientReq.getTasksJson());
        compareField(diffs, "componentsJson", serverState.getComponentsJson(), clientReq.getComponentsJson());
        compareField(diffs, "tempCalculationsJson", serverState.getTempCalculationsJson(), clientReq.getTempCalculationsJson());

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("changedFieldCount", diffs.size());
        summary.put("differences", diffs);
        return toJson(summary);
    }

    private void compareField(List<Map<String, Object>> diffs, String field, String serverVal, String clientVal) {
        String s = serverVal == null ? "" : serverVal;
        String c = clientVal == null ? "" : clientVal;
        if (!Objects.equals(s, c)) {
            Map<String, Object> diff = new LinkedHashMap<>();
            diff.put("field", field);
            diff.put("serverValue", s);
            diff.put("clientValue", c);
            diffs.add(diff);
        }
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }
}
