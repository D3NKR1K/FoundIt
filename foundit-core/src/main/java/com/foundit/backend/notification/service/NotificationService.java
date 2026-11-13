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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    private void send(User recipient, Match match, String message) {
        notificationRepository.save(Notification.builder()
                .recipient(recipient).match(match).message(message).build());
        log.info("Уведомление для User ID {} по матчу {}", recipient.getId(), match.getId());
    }

    @Transactional
    public void createClosureRequestedNotification(Match match, User recipient, User initiator) {
        send(recipient, match, String.format(
                "%s подтвердил(а) передачу вещи. Подтвердите закрытие заявки, если всё прошло успешно.",
                initiator.getUsername()));
    }

    @Transactional
    public void createClosureCompletedNotification(Match match) {
        String msg = "Обе стороны подтвердили передачу вещи. Заявки закрыты.";
        User lost = match.getLostReport().getAuthor();
        User found = match.getFoundReport().getAuthor();
        send(lost, match, msg);
        if (!lost.getId().equals(found.getId())) send(found, match, msg);
    }

    @Transactional
    public void createMatchNotification(Match match) {
        User lostUser = match.getLostReport().getAuthor();
        User foundUser = match.getFoundReport().getAuthor();

        String lostMessage = String.format(
                "У вашей заявки есть подтвержденное совпадение! Свяжитесь с %s для обсуждения деталей встречи.",
                foundUser.getUsername()
        );

        Notification lostNotification = Notification.builder()
                .recipient(lostUser)
                .match(match)
                .message(lostMessage)
                .build();

        Notification notificationToLost = notificationRepository.save(lostNotification);

        log.info("Создано уведомление [id={}] для пользователя [id={}, username={}] по матчу [id={}]. Текст: \"{}\"",
                notificationToLost.getId(),
                lostUser.getId(),
                lostUser.getUsername(),
                match.getId(),
                lostMessage
        );

        if (!foundUser.getId().equals(lostUser.getId())) {
            String foundMessage = String.format(
                    "У вашей заявки есть подтвержденное совпадение! Свяжитесь с %s для обсуждения деталей встречи.",
                    lostUser.getUsername()
            );
            Notification foundNotification = Notification.builder()
                    .recipient(foundUser)
                    .match(match)
                    .message(foundMessage)
                    .build();

            Notification notificationToFound = notificationRepository.save(foundNotification);

            log.info("Создано уведомление [id={}] для пользователя [id={}, username={}] по матчу [id={}]. Текст: \"{}\"",
                    notificationToFound.getId(),
                    foundUser.getId(),
                    foundUser.getUsername(),
                    match.getId(),
                    foundMessage
            );
        } else {
            log.debug("Автор lostReport и foundReport — один и тот же пользователь [id={}]. Второе уведомление не создается.", lostUser.getId());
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