package com.statesync.repository;

import com.statesync.entity.UserSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserSessionRepository extends JpaRepository<UserSession, Long> {
    List<UserSession> findByUserIdOrderByLastHeartbeatAtDesc(Long userId);
    List<UserSession> findByUserIdAndSessionStatusInOrderByLastHeartbeatAtDesc(Long userId, List<String> statuses);
    Optional<UserSession> findBySessionTokenId(String sessionTokenId);
    Optional<UserSession> findByIdAndUserId(Long id, Long userId);
    long countByUserIdAndSessionStatus(Long userId, String sessionStatus);

    @Modifying
    @Query("UPDATE UserSession us SET us.workspace = null WHERE us.workspace.id = :workspaceId")
    void clearWorkspaceReference(@Param("workspaceId") Long workspaceId);
}
