package com.foundit.notification.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SessionRegistry {
    private final Map<String, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();

    public void add(String username, WebSocketSession session) {
        sessions.compute(username, (key, set) -> {
            if (set == null) {
                set = ConcurrentHashMap.newKeySet();
            }
            set.add(session);
            return set;
        });
    }

    public void remove(String username, WebSocketSession session) {
        sessions.computeIfPresent(username, (key, set) -> {
            set.remove(session);
            return set;
        });
    }

    public Set<WebSocketSession> get(String username) {
        return sessions.getOrDefault(username, Set.of());
    }
}