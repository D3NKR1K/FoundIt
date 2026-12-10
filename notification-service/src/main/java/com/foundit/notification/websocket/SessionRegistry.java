package com.foundit.notification.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SessionRegistry {

    private static final int SEND_TIME_LIMIT_MS = 5_000;
    private static final int BUFFER_SIZE_LIMIT_BYTES = 64 * 1024;

    private final Map<String, Map<String, WebSocketSession>> sessions = new ConcurrentHashMap<>();

    public void add(String username, WebSocketSession session) {
        WebSocketSession decorated = new ConcurrentWebSocketSessionDecorator(
                session, SEND_TIME_LIMIT_MS, BUFFER_SIZE_LIMIT_BYTES);

        sessions.compute(username, (key, userSessions) -> {
            if (userSessions == null) {
                userSessions = new ConcurrentHashMap<>();
            }
            userSessions.put(session.getId(), decorated);
            return userSessions;
        });
    }

    public void remove(String username, WebSocketSession session) {
        sessions.computeIfPresent(username, (key, userSessions) -> {
            userSessions.remove(session.getId());
            return userSessions.isEmpty() ? null : userSessions;
        });
    }

    public Collection<WebSocketSession> get(String username) {
        Map<String, WebSocketSession> userSessions = sessions.get(username);
        return userSessions == null ? List.of() : List.copyOf(userSessions.values());
    }
}