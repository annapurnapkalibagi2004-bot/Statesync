package com.statesync.controller;

import com.statesync.dto.StateDtos;
import com.statesync.security.UserPrincipal;
import com.statesync.service.StateSyncService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/states")
public class StateController {

    private final StateSyncService stateSyncService;

    public StateController(StateSyncService stateSyncService) {
        this.stateSyncService = stateSyncService;
    }

    @PostMapping("/save")
    public ResponseEntity<StateDtos.StateResponseDto> saveState(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody StateDtos.SaveStateRequest request) {
        return ResponseEntity.ok(stateSyncService.saveOrSyncState(principal.getId(), request));
    }

    @GetMapping("/{workspaceId}")
    public ResponseEntity<StateDtos.StateResponseDto> getState(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long workspaceId) {
        return ResponseEntity.ok(stateSyncService.getWorkspaceState(workspaceId, principal.getId()));
    }

    @PutMapping("/{workspaceId}")
    public ResponseEntity<StateDtos.StateResponseDto> updateState(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long workspaceId,
            @RequestBody StateDtos.SaveStateRequest request) {
        request.setWorkspaceId(workspaceId);
        return ResponseEntity.ok(stateSyncService.saveOrSyncState(principal.getId(), request));
    }

    @GetMapping("/{workspaceId}/restore")
    public ResponseEntity<StateDtos.RestoreStateResponseDto> restoreState(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long workspaceId,
            @RequestHeader(value = "X-Session-Token", required = false) String sessionTokenId,
            @RequestHeader(value = "X-Device-Id", required = false) String deviceIdentifier) {
        return ResponseEntity.ok(stateSyncService.restoreWorkspaceState(
                workspaceId, principal.getId(), sessionTokenId, deviceIdentifier));
    }
}
