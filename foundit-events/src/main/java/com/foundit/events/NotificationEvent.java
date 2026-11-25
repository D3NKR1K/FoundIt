package com.foundit.events;

import java.time.OffsetDateTime;
import java.util.UUID;

public record NotificationEvent(
        UUID eventId,
        NotificationEventType type,
        UUID recipientId,
        String recipientUsername,
        UUID matchId,
        String message,
        OffsetDateTime createdAt
) {
    public static NotificationEvent of(NotificationEventType type, UUID recipientId, String recipientUsername,
                                       UUID matchId, String message) {
        return new NotificationEvent(UUID.randomUUID(), type, recipientId, recipientUsername,
                matchId, message, OffsetDateTime.now());
    }
}