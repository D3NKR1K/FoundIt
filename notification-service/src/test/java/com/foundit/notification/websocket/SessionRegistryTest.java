package com.foundit.notification.websocket;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.WebSocketSession;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SessionRegistryTest {

    private SessionRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new SessionRegistry();
    }

    @Test
    void shouldAddAndRetrieveSession() {
        WebSocketSession session = mockSession("s1");

        registry.add("alice", session);

        assertEquals(1, registry.get("alice").size());
        assertTrue(registry.get("alice").stream().anyMatch(s -> "s1".equals(s.getId())));
    }

    @Test
    void shouldKeepOtherSessionsWhenRemovingOne() {
        WebSocketSession s1 = mockSession("s1");
        WebSocketSession s2 = mockSession("s2");

        registry.add("alice", s1);
        registry.add("alice", s2);
        registry.remove("alice", s1);

        assertEquals(1, registry.get("alice").size());
        assertTrue(registry.get("alice").stream().anyMatch(s -> "s2".equals(s.getId())));
    }

    @Test
    void shouldReturnEmptyCollectionAfterRemovingLastSession() {
        WebSocketSession session = mockSession("s1");

        registry.add("alice", session);
        registry.remove("alice", session);

        assertTrue(registry.get("alice").isEmpty());
    }

    private WebSocketSession mockSession(String id) {
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn(id);
        return session;
    }
}