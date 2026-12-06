package com.statesync.repository;

import com.statesync.entity.StateVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StateVersionRepository extends JpaRepository<StateVersion, Long> {
    List<StateVersion> findByWorkspaceIdAndUserIdOrderByVersionNumberDesc(Long workspaceId, Long userId);
    Optional<StateVersion> findByIdAndWorkspaceIdAndUserId(Long id, Long workspaceId, Long userId);
    Optional<StateVersion> findByWorkspaceIdAndVersionNumber(Long workspaceId, Long versionNumber);
    Optional<StateVersion> findTopByWorkspaceIdOrderByVersionNumberDesc(Long workspaceId);
    void deleteByWorkspaceId(Long workspaceId);
}
