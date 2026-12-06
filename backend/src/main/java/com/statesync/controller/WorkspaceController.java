package com.statesync.controller;

import com.statesync.dto.WorkspaceDtos;
import com.statesync.security.UserPrincipal;
import com.statesync.service.WorkspaceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/workspaces")
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    public WorkspaceController(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @PostMapping
    public ResponseEntity<WorkspaceDtos.WorkspaceDto> createWorkspace(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody WorkspaceDtos.CreateWorkspaceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(workspaceService.createWorkspace(principal.getId(), request));
    }

    @GetMapping
    public ResponseEntity<List<WorkspaceDtos.WorkspaceDto>> listWorkspaces(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(workspaceService.getUserWorkspaces(principal.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<WorkspaceDtos.WorkspaceDto> getWorkspace(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ResponseEntity.ok(workspaceService.getWorkspace(id, principal.getId()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<WorkspaceDtos.WorkspaceDto> updateWorkspace(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody WorkspaceDtos.UpdateWorkspaceRequest request) {
        return ResponseEntity.ok(workspaceService.updateWorkspace(id, principal.getId(), request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteWorkspace(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        workspaceService.deleteWorkspace(id, principal.getId());
        return ResponseEntity.ok(Map.of("message", "Workspace deleted successfully"));
    }
}
