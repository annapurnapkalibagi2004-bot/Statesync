package com.statesync.controller;

import com.statesync.dto.HistoryDtos;
import com.statesync.dto.StateDtos;
import com.statesync.security.UserPrincipal;
import com.statesync.service.StateSyncService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sync")
public class SyncController {

    private final StateSyncService stateSyncService;

    public SyncController(StateSyncService stateSyncService) {
        this.stateSyncService = stateSyncService;
    }

    @PostMapping
    public ResponseEntity<StateDtos.StateResponseDto> syncState(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody StateDtos.SaveStateRequest request) {
        if (request.getSyncType() == null || request.getSyncType().isBlank()) {
            request.setSyncType("MANUAL_SYNC");
        }
        return ResponseEntity.ok(stateSyncService.saveOrSyncState(principal.getId(), request));
    }

    @GetMapping("/status")
    public ResponseEntity<StateDtos.SyncStatusDto> getSyncStatus(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(stateSyncService.getSyncStatus(principal.getId()));
    }

    @PostMapping("/offline-queue")
    public ResponseEntity<StateDtos.SyncBatchResultDto> syncOfflineQueue(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody StateDtos.OfflineQueueSyncRequest request) {
        return ResponseEntity.ok(stateSyncService.syncOfflineQueue(principal.getId(), request));
    }

    @GetMapping("/history")
    public ResponseEntity<List<HistoryDtos.SyncHistoryDto>> getSyncHistory(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(stateSyncService.getSyncHistory(principal.getId()));
    }
}
