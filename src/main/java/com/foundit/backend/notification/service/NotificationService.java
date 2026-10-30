package com.foundit.backend.notification.service;

import com.foundit.backend.common.dto.PageResponseDto;
import com.foundit.backend.exception.NotFoundException;
import com.foundit.backend.notification.dto.NotificationResponseDto;
import com.foundit.backend.notification.dto.ReadAllResponseDto;
import com.foundit.backend.notification.dto.UnreadCountResponseDto;
import com.foundit.backend.notification.entity.Notification;
import com.foundit.backend.notification.repository.NotificationRepository;
import com.foundit.backend.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    @Transactional(readOnly = true)
    public PageResponseDto<NotificationResponseDto> getMyNotifications(User currentUser, Boolean isRead, Pageable pageable) {
        UUID userId = currentUser.getId();
        Page<Notification> page = (isRead == null)
                ? notificationRepository.findByRecipientId(userId, pageable)
                : notificationRepository.findByRecipientIdAndIsRead(userId, isRead, pageable);
        return PageResponseDto.of(page.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public UnreadCountResponseDto getUnreadCount(User currentUser) {
        UUID userId = currentUser.getId();
        return new UnreadCountResponseDto(
                notificationRepository.countByRecipientIdAndIsReadFalse(userId)
        );
    }

    @Transactional
    public NotificationResponseDto markAsRead(User currentUser, UUID notificationId) {
        UUID userId = currentUser.getId();
        Notification notification = notificationRepository
                .findByIdAndRecipientId(notificationId, userId)
                .orElseThrow(() -> new NotFoundException(
                        "Уведомление не найдено: " + notificationId
                ));
        notification.setRead(true);
        return toResponse(notificationRepository.save(notification));
    }

    @Transactional
    public ReadAllResponseDto markAllAsRead(User currentUser) {
        UUID userId = currentUser.getId();
        int updated = notificationRepository.markAllAsReadByRecipientId(userId);
        return new ReadAllResponseDto(updated);
    }

    private NotificationResponseDto toResponse(Notification n) {
        return new NotificationResponseDto(
                n.getId(),
                n.getMatch() != null ? n.getMatch().getId() : null,
                n.getMessage(),
                n.isRead(),
                n.getCreatedAt()
        );
    }
}
