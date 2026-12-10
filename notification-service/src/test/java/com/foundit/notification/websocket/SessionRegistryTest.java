package com.foundit.notification.websocket;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.WebSocketSession;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class SessionRegistryTest {

    private SessionRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new SessionRegistry();
    }

    @Test
    void shouldAddAndRetrieveSession() {
        WebSocketSession session = mock(WebSocketSession.class);

        registry.add("alice", session);

        assertEquals(1, registry.get("alice").size());
        assertTrue(registry.get("alice").contains(session));
    }

    @Test
    void shouldKeepOtherSessionsWhenRemovingOne() {
        WebSocketSession s1 = mock(WebSocketSession.class);
        WebSocketSession s2 = mock(WebSocketSession.class);

        registry.add("alice", s1);
        registry.add("alice", s2);
        registry.remove("alice", s1);

        assertEquals(1, registry.get("alice").size());
        assertTrue(registry.get("alice").contains(s2));
    }

    @Test
    void shouldReturnEmptySetAfterRemovingLastSession() {
        WebSocketSession session = mock(WebSocketSession.class);

        registry.add("alice", session);
        registry.remove("alice", session);

        assertTrue(registry.get("alice").isEmpty());
    }
}