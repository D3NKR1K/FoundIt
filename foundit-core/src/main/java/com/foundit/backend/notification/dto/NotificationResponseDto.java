package com.foundit.backend.notification.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record NotificationResponseDto(
        UUID id,
        UUID matchId,
        String message,
        boolean isRead,
        OffsetDateTime createdAt
) {}
