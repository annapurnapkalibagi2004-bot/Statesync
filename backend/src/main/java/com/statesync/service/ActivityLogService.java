package com.statesync.service;

import com.statesync.dto.HistoryDtos;
import com.statesync.entity.ActivityLog;
import com.statesync.entity.Device;
import com.statesync.entity.User;
import com.statesync.entity.Workspace;
import com.statesync.repository.ActivityLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    public ActivityLogService(ActivityLogRepository activityLogRepository) {
        this.activityLogRepository = activityLogRepository;
    }

    @Transactional
    public void log(User user, Workspace workspace, Device device, String actionType, String description, String metadataJson) {
        ActivityLog log = new ActivityLog();
        log.setUser(user);
        log.setWorkspace(workspace);
        log.setDevice(device);
        log.setActionType(actionType);
        log.setDescription(description);
        log.setMetadataJson(metadataJson);
        activityLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<HistoryDtos.ActivityLogDto> getUserActivity(Long userId) {
        return activityLogRepository.findTop100ByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<HistoryDtos.ActivityLogDto> getWorkspaceActivity(Long workspaceId, Long userId) {
        return activityLogRepository.findByWorkspaceIdAndUserIdOrderByCreatedAtDesc(workspaceId, userId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    private HistoryDtos.ActivityLogDto toDto(ActivityLog log) {
        HistoryDtos.ActivityLogDto dto = new HistoryDtos.ActivityLogDto();
        dto.setId(log.getId());
        dto.setWorkspaceId(log.getWorkspace() != null ? log.getWorkspace().getId() : null);
        dto.setWorkspaceTitle(log.getWorkspace() != null ? log.getWorkspace().getTitle() : null);
        dto.setDeviceName(log.getDevice() != null ? log.getDevice().getDeviceName() : "Web Browser");
        dto.setActionType(log.getActionType());
        dto.setDescription(log.getDescription());
        dto.setMetadataJson(log.getMetadataJson());
        dto.setCreatedAt(log.getCreatedAt());
        return dto;
    }
}
