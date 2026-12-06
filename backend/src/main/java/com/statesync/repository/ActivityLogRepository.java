package com.statesync.repository;

import com.statesync.entity.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {
    List<ActivityLog> findTop100ByUserIdOrderByCreatedAtDesc(Long userId);
    List<ActivityLog> findByWorkspaceIdAndUserIdOrderByCreatedAtDesc(Long workspaceId, Long userId);

    @Modifying
    @Query("UPDATE ActivityLog al SET al.workspace = null WHERE al.workspace.id = :workspaceId")
    void clearWorkspaceReference(@Param("workspaceId") Long workspaceId);
}
