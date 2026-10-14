package com.foundit.backend;

import com.foundit.backend.mathing.entity.Match;
import com.foundit.backend.mathing.entity.MatchStatus;
import com.foundit.backend.mathing.repository.MatchRepository;
import com.foundit.backend.notification.entity.Notification;
import com.foundit.backend.notification.repository.NotificationRepository;
import com.foundit.backend.report.entity.Report;
import com.foundit.backend.report.entity.ReportKind;
import com.foundit.backend.report.entity.ReportStatus;
import com.foundit.backend.report.repository.ReportRepository;
import com.foundit.backend.user.entity.User;

import com.foundit.backend.user.entity.UserRole;
import com.foundit.backend.user.repository.UserRepository;
import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.docker.compose.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true"
})
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import(TestcontainersConfiguration.class)
class NotificationRepositoryTest {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private MatchRepository matchRepository;

    private UUID recipientId;
    private UUID matchId;

    @BeforeEach
    void setUp() {
        User recipient = userRepository.saveAndFlush(
                User.builder()
                        .email("notification-user@example.com")
                        .passwordHash("test-password-hash")
                        .displayName("Notification User")
                        .role(UserRole.User)
                        .build()
        );

        User finder = userRepository.saveAndFlush(
                User.builder()
                        .email("notification-finder@example.com")
                        .passwordHash("test-password-hash")
                        .displayName("Notification Finder")
                        .role(UserRole.User)
                        .build()
        );

        Report lostReport = reportRepository.saveAndFlush(
                Report.builder()
                        .author(recipient)
                        .kind(ReportKind.Lost)
                        .title("Потерян футляр")
                        .description("Чёрный футляр")
                        .category("Аксессуары")
                        .city("Самара")
                        .location("Университет")
                        .occurredAt(
                                OffsetDateTime.parse("2026-10-14T12:00:00Z")
                        )
                        .status(ReportStatus.Open)
                        .build()
        );

        Report foundReport = reportRepository.saveAndFlush(
                Report.builder()
                        .author(finder)
                        .kind(ReportKind.Found)
                        .title("Найден футляр")
                        .description("Чёрный футляр")
                        .category("Аксессуары")
                        .city("Самара")
                        .location("Университет")
                        .occurredAt(
                                OffsetDateTime.parse("2026-10-14T13:00:00Z")
                        )
                        .status(ReportStatus.Open)
                        .build()
        );

        Match match = matchRepository.saveAndFlush(
                Match.builder()
                        .lostReport(lostReport)
                        .foundReport(foundReport)
                        .score(90)
                        .status(MatchStatus.Pending)
                        .build()
        );

        recipientId = recipient.getId();
        matchId = match.getId();

        entityManager.clear();
    }

    private Notification newNotification(String message) {
        return Notification.builder()
                .recipient(entityManager.getReference(User.class, recipientId))
                .match(entityManager.getReference(Match.class, matchId))
                .message(message)
                .build();
    }

    // CREATE

    @Test
    @DisplayName("Create: сохраняет непрочитанное уведомление")
    void shouldCreateNotification() {
        Notification saved = notificationRepository.saveAndFlush(
                newNotification("Возможное совпадение найдено")
        );

        UUID notificationId = saved.getId();

        assertThat(notificationId).isNotNull();

        entityManager.clear();

        Notification found = notificationRepository
                .findById(notificationId)
                .orElseThrow();

        assertThat(found.getRecipient().getId()).isEqualTo(recipientId);
        assertThat(found.getMatch().getId()).isEqualTo(matchId);
        assertThat(found.getMessage())
                .isEqualTo("Возможное совпадение найдено");
        assertThat(found.isRead()).isFalse();
        assertThat(found.getCreatedAt()).isNotNull();
    }

    // READ

    @Test
    @DisplayName("Read: находит уведомление по id")
    void shouldFindById() {
        Notification saved = notificationRepository.saveAndFlush(
                newNotification("Совпадение подтверждено")
        );

        UUID notificationId = saved.getId();

        entityManager.clear();

        Notification found = notificationRepository
                .findById(notificationId)
                .orElseThrow();

        assertThat(found.getId()).isEqualTo(notificationId);
        assertThat(found.getMessage())
                .isEqualTo("Совпадение подтверждено");
    }

    @Test
    @DisplayName("Read: неизвестный id возвращает пустой результат")
    void shouldReturnEmptyForUnknownId() {
        assertThat(notificationRepository.findById(UUID.randomUUID()))
                .isEmpty();
    }

    @Test
    @DisplayName("Read: возвращает сохранённые уведомления")
    void shouldFindAllNotifications() {
        Notification first = notificationRepository.saveAndFlush(
                newNotification("Первое уведомление")
        );

        Notification second = notificationRepository.saveAndFlush(
                newNotification("Второе уведомление")
        );

        UUID firstId = first.getId();
        UUID secondId = second.getId();

        entityManager.clear();

        assertThat(notificationRepository.findAll())
                .extracting(Notification::getId)
                .contains(firstId, secondId);
    }

    // UPDATE

    @Test
    @DisplayName("Update: отмечает уведомление прочитанным")
    void shouldMarkAsRead() {
        Notification saved = notificationRepository.saveAndFlush(
                newNotification("Совпадение подтверждено")
        );

        UUID notificationId = saved.getId();

        entityManager.clear();

        Notification notification = notificationRepository
                .findById(notificationId)
                .orElseThrow();

        var originalCreatedAt = notification.getCreatedAt();
        String originalMessage = notification.getMessage();

        notification.setRead(true);

        notificationRepository.saveAndFlush(notification);
        entityManager.clear();

        Notification updated = notificationRepository
                .findById(notificationId)
                .orElseThrow();

        assertThat(updated.isRead()).isTrue();
        assertThat(updated.getRecipient().getId()).isEqualTo(recipientId);
        assertThat(updated.getMatch().getId()).isEqualTo(matchId);
        assertThat(updated.getMessage()).isEqualTo(originalMessage);
        assertThat(updated.getCreatedAt()).isEqualTo(originalCreatedAt);
    }

    // DELETE

    @Test
    @DisplayName("Delete: удаляет уведомление, сохраняя пользователя и match")
    void shouldDeleteNotification() {
        Notification saved = notificationRepository.saveAndFlush(
                newNotification("Уведомление для удаления")
        );

        UUID notificationId = saved.getId();

        entityManager.clear();

        notificationRepository.deleteById(notificationId);
        entityManager.flush();
        entityManager.clear();

        assertThat(notificationRepository.findById(notificationId))
                .isEmpty();

        assertThat(matchRepository.findById(matchId))
                .isPresent();

        assertThat(userRepository.findById(recipientId))
                .isPresent();
    }

    @Test
    @DisplayName("Delete: неизвестный id не изменяет количество уведомлений")
    void shouldIgnoreUnknownIdOnDelete() {
        long countBefore = notificationRepository.count();

        notificationRepository.deleteById(UUID.randomUUID());
        entityManager.flush();
        entityManager.clear();

        assertThat(notificationRepository.count()).isEqualTo(countBefore);
    }
}