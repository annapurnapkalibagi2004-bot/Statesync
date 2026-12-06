package com.statesync.controller;

import com.statesync.dto.HistoryDtos;
import com.statesync.security.UserPrincipal;
import com.statesync.service.ActivityLogService;
import com.statesync.service.StateSyncService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DashboardController {

    private final StateSyncService stateSyncService;
    private final ActivityLogService activityLogService;

    public DashboardController(StateSyncService stateSyncService, ActivityLogService activityLogService) {
        this.stateSyncService = stateSyncService;
        this.activityLogService = activityLogService;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "StateSync Backend"));
    }

    @GetMapping("/dashboard/summary")
    public ResponseEntity<HistoryDtos.DashboardSummaryDto> getDashboardSummary(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(stateSyncService.getDashboardSummary(principal.getId()));
    }

    @GetMapping("/activity")
    public ResponseEntity<List<HistoryDtos.ActivityLogDto>> getActivity(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(activityLogService.getUserActivity(principal.getId()));
    }
}
