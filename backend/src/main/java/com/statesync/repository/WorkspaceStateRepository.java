package com.statesync.repository;

import com.statesync.entity.WorkspaceState;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkspaceStateRepository extends JpaRepository<WorkspaceState, Long> {
    Optional<WorkspaceState> findByWorkspaceIdAndUserId(Long workspaceId, Long userId);
    Optional<WorkspaceState> findByWorkspaceId(Long workspaceId);
    List<WorkspaceState> findByUserIdOrderByLastActiveAtDesc(Long userId);
    long countByUserIdAndIsDirtyTrue(Long userId);
    void deleteByWorkspaceId(Long workspaceId);
}
