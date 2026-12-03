package com.network.project.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;
import java.util.Map;

@Component
public class WebSocketPresenceEventListener {

    private static final Logger log = LoggerFactory.getLogger(WebSocketPresenceEventListener.class);

    private final SimpMessagingTemplate messagingTemplate;

    public WebSocketPresenceEventListener(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @EventListener
    public void handleSessionConnected(SessionConnectedEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();
        Long userId = extractUserId(accessor.getUser());
        if (userId != null) {
            WebSocketChannelInterceptor.registerSession(sessionId, userId);
            broadcastPresence(userId, true);
        }
    }

    @EventListener
    public void handleSessionDisconnect(SessionDisconnectEvent event) {
        String sessionId = event.getSessionId();
        Long offlineUserId = WebSocketChannelInterceptor.unregisterSession(sessionId);
        if (offlineUserId != null) {
            log.info("User went offline (all WebSocket sessions closed). UserId: {}", offlineUserId);
            broadcastPresence(offlineUserId, false);
        }
    }

    public void broadcastPresence(Long userId, boolean online) {
        if (userId == null) return;
        try {
            messagingTemplate.convertAndSend("/topic/presence", Map.of(
                    "userId", userId,
                    "online", online
            ));
        } catch (Exception e) {
            log.warn("Khong the broadcast trang thai presence cho user {}: {}", userId, e.getMessage());
        }
    }

    public void sendForceLogout(String email, String newSessionId, String reason) {
        if (email == null) return;
        try {
            messagingTemplate.convertAndSendToUser(email, "/queue/session", Map.of(
                    "type", "FORCE_LOGOUT",
                    "newSessionId", newSessionId != null ? newSessionId : "",
                    "reason", reason
            ));
        } catch (Exception e) {
            log.warn("Khong the gui FORCE_LOGOUT cho {}: {}", email, e.getMessage());
        }
    }

    private Long extractUserId(Principal principal) {
        if (principal instanceof UsernamePasswordAuthenticationToken auth
                && auth.getPrincipal() instanceof UserPrincipal userPrincipal) {
            return userPrincipal.getId();
        }
        return null;
    }
}
