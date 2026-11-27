package com.foundit.notification.messaging;

import com.foundit.events.EventConstants;
import com.foundit.events.NotificationEvent;
import com.foundit.notification.websocket.SessionRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationListener {

    private final SessionRegistry registry;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = EventConstants.QUEUE)
    public void onEvent(NotificationEvent event) {
        log.info("[RabbitMQ] Получено событие {} ({}) для {}",
                event.eventId(), event.type(), event.recipientUsername());

        Set<WebSocketSession> sessions = registry.get(event.recipientUsername());
        if (sessions.isEmpty()) {
            log.info("[WS] Получатель {} офлайн, уведомление не доставлено", event.recipientUsername());
            return;
        }

        String json = objectMapper.writeValueAsString(event);
        for (WebSocketSession s : sessions) {
            try {
                synchronized (s) {
                    s.sendMessage(new TextMessage(json));
                }
                log.info("[WS] Отправлено {} (session {})", event.recipientUsername(), s.getId());
            } catch (IOException e) {
                log.warn("[WS] Ошибка отправки (session {}): {}", s.getId(), e.getMessage());
            }
        }
    }
}