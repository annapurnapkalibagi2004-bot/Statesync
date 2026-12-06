package com.statesync.websocket;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Service
public class SyncNotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    public SyncNotificationService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void notifyUser(Long userId, String eventType, Long workspaceId, Object payload) {
        Map<String, Object> message = new HashMap<>();
        message.put("eventType", eventType);
        message.put("workspaceId", workspaceId);
        message.put("timestamp", Instant.now().toString());
        message.put("payload", payload);
        messagingTemplate.convertAndSend("/topic/sync/" + userId, message);
    }
}
