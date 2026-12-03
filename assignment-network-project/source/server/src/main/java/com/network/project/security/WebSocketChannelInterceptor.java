package com.network.project.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class WebSocketChannelInterceptor implements ChannelInterceptor {

    private static final Logger log = LoggerFactory.getLogger(WebSocketChannelInterceptor.class);

    private final JwtTokenProvider tokenProvider;
    private final CustomUserDetailsService userDetailsService;

    // Theo doi session theo tung user de xu ly dung nhieu tab va tat tab dot ngot
    private static final ConcurrentHashMap<Long, Set<String>> userSessions = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Long> sessionToUser = new ConcurrentHashMap<>();

    public WebSocketChannelInterceptor(JwtTokenProvider tokenProvider, CustomUserDetailsService userDetailsService) {
        this.tokenProvider = tokenProvider;
        this.userDetailsService = userDetailsService;
    }

    public static boolean isUserOnline(Long userId) {
        if (userId == null) return false;
        Set<String> sessions = userSessions.get(userId);
        return sessions != null && !sessions.isEmpty();
    }

    public static boolean registerSession(String sessionId, Long userId) {
        if (sessionId == null || userId == null) return false;
        sessionToUser.put(sessionId, userId);
        boolean[] becameOnline = { false };
        userSessions.compute(userId, (id, existing) -> {
            Set<String> set = existing != null ? existing : Collections.newSetFromMap(new ConcurrentHashMap<>());
            if (set.isEmpty()) {
                becameOnline[0] = true;
            }
            set.add(sessionId);
            return set;
        });
        return becameOnline[0];
    }

    public static Long unregisterSession(String sessionId) {
        if (sessionId == null) return null;
        Long userId = sessionToUser.remove(sessionId);
        if (userId == null) return null;

        boolean[] becameOffline = { false };
        userSessions.computeIfPresent(userId, (id, existing) -> {
            existing.remove(sessionId);
            if (existing.isEmpty()) {
                becameOffline[0] = true;
                return null;
            }
            return existing;
        });
        return becameOffline[0] ? userId : null;
    }

    public static boolean forceOffline(Long userId) {
        if (userId == null) return false;
        Set<String> removed = userSessions.remove(userId);
        if (removed != null && !removed.isEmpty()) {
            for (String sid : removed) {
                sessionToUser.remove(sid);
            }
            return true;
        }
        return false;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            String token = accessor.getFirstNativeHeader("Authorization");
            if (!StringUtils.hasText(token)) {
                token = accessor.getFirstNativeHeader("token");
            }

            if (StringUtils.hasText(token) && token.startsWith("Bearer ")) {
                token = token.substring(7);
            }

            if (StringUtils.hasText(token) && tokenProvider.validateToken(token)) {
                String email = tokenProvider.getEmailFromToken(token);
                UserDetails userDetails = userDetailsService.loadUserByUsername(email);
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

                accessor.setUser(authentication);
                Long userId = tokenProvider.getUserIdFromToken(token);
                if (userId != null && accessor.getSessionId() != null) {
                    registerSession(accessor.getSessionId(), userId);
                    log.info("WebSocket client connected. UserId: {}, SessionId: {}", userId, accessor.getSessionId());
                }
            } else {
                log.warn("WebSocket STOMP CONNECT unauthorized: Missing or invalid token");
                throw new IllegalArgumentException("Token xac thuc WebSocket khong hop le");
            }
        }

        return message;
    }
}
