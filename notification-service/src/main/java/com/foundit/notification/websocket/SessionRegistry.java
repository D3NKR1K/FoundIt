package com.foundit.notification.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SessionRegistry {
    private final Map<String, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();

    public void add(String username, WebSocketSession s) {
        sessions.computeIfAbsent(username, k -> ConcurrentHashMap.newKeySet()).add(s);
    }

    public void remove(String username, WebSocketSession s) {
        Set<WebSocketSession> set = sessions.get(username);
        if (set != null) {
            set.remove(s);
            if (set.isEmpty()) sessions.remove(username);
        }
    }

    public Set<WebSocketSession> get(String username) {
        return sessions.getOrDefault(username, Set.of());
    }
}