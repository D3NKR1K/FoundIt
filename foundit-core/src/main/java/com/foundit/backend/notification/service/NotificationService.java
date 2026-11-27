package com.foundit.backend.notification.service;

import com.foundit.backend.common.dto.PageResponseDto;
import com.foundit.backend.exception.NotFoundException;
import com.foundit.backend.matching.entity.Match;
import com.foundit.backend.notification.dto.NotificationResponseDto;
import com.foundit.backend.notification.dto.ReadAllResponseDto;
import com.foundit.backend.notification.dto.UnreadCountResponseDto;
import com.foundit.backend.notification.entity.Notification;
import com.foundit.backend.notification.repository.NotificationRepository;
import com.foundit.backend.user.entity.User;
import com.foundit.backend.user.repository.UserRepository;
import com.foundit.events.NotificationEvent;
import com.foundit.events.NotificationEventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final ApplicationEventPublisher eventPublisher;
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    private void send(User recipient, Match match, String message, NotificationEventType type) {
        notificationRepository.save(Notification.builder()
                .recipient(recipient).match(match).message(message).build());
        log.info("Уведомление для User ID {} по матчу {}", recipient.getId(), match.getId());
        eventPublisher.publishEvent(NotificationEvent.of(
                type, recipient.getId(), recipient.getUsername(), match.getId(), message));
    }

    @Transactional
    public void createClosureRequestedNotification(Match match, User recipient, User initiator) {
        send(recipient, match, String.format(
                "%s подтвердил(а) передачу вещи. Подтвердите закрытие заявки, если всё прошло успешно.",
                initiator.getUsername()), NotificationEventType.CLOSURE_REQUESTED);
    }

    @Transactional
    public void createClosureCompletedNotification(Match match) {
        String msg = "Обе стороны подтвердили передачу вещи. Заявки закрыты.";
        User lost = match.getLostReport().getAuthor();
        User found = match.getFoundReport().getAuthor();
        send(lost, match, msg, NotificationEventType.CLOSURE_COMPLETED);
        if (!lost.getId().equals(found.getId()))
            send(found, match, msg, NotificationEventType.CLOSURE_COMPLETED);
    }

    @Transactional
    public void createMatchNotification(Match match) {
        User lostUser = match.getLostReport().getAuthor();
        User foundUser = match.getFoundReport().getAuthor();
        String template = "У вашей заявки есть подтвержденное совпадение! Свяжитесь с %s для обсуждения деталей встречи.";

        send(lostUser, match, String.format(template, foundUser.getUsername()),
                NotificationEventType.MATCH_CONFIRMED);
        if (!foundUser.getId().equals(lostUser.getId())) {
            send(foundUser, match, String.format(template, lostUser.getUsername()),
                    NotificationEventType.MATCH_CONFIRMED);
        }
    }

    @Transactional(readOnly = true)
    public PageResponseDto<NotificationResponseDto> getMyNotifications(User currentUser, Boolean isRead, Pageable pageable) {
        UUID userId = currentUser.getId();
        log.debug("Запрос уведомлений для User ID: {}, filter isRead: {}, page: {}, size: {}",
                userId, isRead, pageable.getPageNumber(), pageable.getPageSize());

        Page<Notification> page = (isRead == null)
                ? notificationRepository.findByRecipientId(userId, pageable)
                : notificationRepository.findByRecipientIdAndIsRead(userId, isRead, pageable);

        log.debug("Найдено {} уведомлений для User ID: {} (всего: {})",
                page.getNumberOfElements(), userId, page.getTotalElements());

        return PageResponseDto.of(page.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public UnreadCountResponseDto getUnreadCount(User currentUser) {
        UUID userId = currentUser.getId();
        int count = notificationRepository.countByRecipientIdAndIsReadFalse(userId);

        log.debug("Запрошен счетчик непрочитанных уведомлений для User ID: {}. Результат: {}", userId, count);

        return new UnreadCountResponseDto(count);
    }

    @Transactional
    public NotificationResponseDto markAsRead(User currentUser, UUID notificationId) {
        UUID userId = currentUser.getId();
        log.info("Попытка отметить уведомление как прочитанное. User ID: {}, Notification ID: {}", userId, notificationId);

        Notification notification = notificationRepository
                .findByIdAndRecipientId(notificationId, userId)
                .orElseThrow(() -> {
                    log.warn("Отказ в прочтении: уведомление ID: {} не найдено для User ID: {}", notificationId, userId);
                    return new NotFoundException("Уведомление не найдено: " + notificationId);
                });

        notification.setRead(true);
        Notification saved = notificationRepository.save(notification);

        log.info("Уведомление ID: {} успешно прочитано пользователем ID: {}", saved.getId(), userId);

        return toResponse(saved);
    }

    @Transactional
    public ReadAllResponseDto markAllAsRead(User currentUser) {
        UUID userId = currentUser.getId();
        log.info("Запрос на прочтение всех уведомлений для User ID: {}", userId);

        int updated = notificationRepository.markAllAsReadByRecipientId(userId);

        log.info("Прочитано {} уведомлений для User ID: {}", updated, userId);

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