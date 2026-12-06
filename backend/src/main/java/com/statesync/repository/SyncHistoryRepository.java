package com.statesync.repository;

import com.statesync.entity.SyncHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SyncHistoryRepository extends JpaRepository<SyncHistory, Long> {
    List<SyncHistory> findTop50ByUserIdOrderBySyncedAtDesc(Long userId);
    List<SyncHistory> findByWorkspaceIdAndUserIdOrderBySyncedAtDesc(Long workspaceId, Long userId);
    Optional<SyncHistory> findTopByUserIdOrderBySyncedAtDesc(Long userId);
    void deleteByWorkspaceId(Long workspaceId);
}
