package com.statesync.controller;

import com.statesync.dto.HistoryDtos;
import com.statesync.dto.StateDtos;
import com.statesync.security.UserPrincipal;
import com.statesync.service.VersionHistoryService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/versions")
public class VersionController {

    private final VersionHistoryService versionHistoryService;

    public VersionController(VersionHistoryService versionHistoryService) {
        this.versionHistoryService = versionHistoryService;
    }

    @GetMapping("/{workspaceId}")
    public ResponseEntity<List<HistoryDtos.StateVersionDto>> getWorkspaceVersions(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long workspaceId) {
        return ResponseEntity.ok(versionHistoryService.getWorkspaceVersions(workspaceId, principal.getId()));
    }

    @GetMapping("/{workspaceId}/{versionId}")
    public ResponseEntity<HistoryDtos.StateVersionDto> getVersion(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long workspaceId,
            @PathVariable Long versionId) {
        return ResponseEntity.ok(versionHistoryService.getVersion(workspaceId, versionId, principal.getId()));
    }

    @PostMapping("/restore")
    public ResponseEntity<StateDtos.StateResponseDto> restoreVersion(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody HistoryDtos.RestoreVersionRequest request) {
        return ResponseEntity.ok(versionHistoryService.restoreVersion(principal.getId(), request));
    }
}
