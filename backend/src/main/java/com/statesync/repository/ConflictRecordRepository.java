package com.statesync.repository;

import com.statesync.entity.ConflictRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ConflictRecordRepository extends JpaRepository<ConflictRecord, Long> {
    List<ConflictRecord> findByUserIdOrderByDetectedAtDesc(Long userId);
    List<ConflictRecord> findByUserIdAndResolutionStatusOrderByDetectedAtDesc(Long userId, String resolutionStatus);
    Optional<ConflictRecord> findByIdAndUserId(Long id, Long userId);
    long countByUserIdAndResolutionStatus(Long userId, String resolutionStatus);
    void deleteByWorkspaceId(Long workspaceId);
}
