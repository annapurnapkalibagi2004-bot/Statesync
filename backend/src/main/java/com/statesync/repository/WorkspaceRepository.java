package com.statesync.repository;

import com.statesync.entity.Workspace;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkspaceRepository extends JpaRepository<Workspace, Long> {
    List<Workspace> findByUserIdAndIsArchivedFalseOrderByUpdatedAtDesc(Long userId);
    List<Workspace> findByUserIdOrderByUpdatedAtDesc(Long userId);
    Optional<Workspace> findByIdAndUserId(Long id, Long userId);
    long countByUserIdAndIsArchivedFalse(Long userId);
}
