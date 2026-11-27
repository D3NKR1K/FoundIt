package com.foundit.backend.notification.messaging;

import com.foundit.events.EventConstants;
import com.foundit.events.NotificationEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onEvent(NotificationEvent event) {
        String routingKey = event.type().name().toLowerCase().replace('_', '.');
        rabbitTemplate.convertAndSend(EventConstants.EXCHANGE, routingKey, event);
        log.info("[RabbitMQ] Опубликовано событие {} (key={}) для User ID {}, матч {}",
                event.eventId(), routingKey, event.recipientId(), event.matchId());
    }
}
