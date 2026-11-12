package com.foundit.backend;

import com.foundit.backend.matching.entity.Match;
import com.foundit.backend.matching.entity.MatchStatus;
import com.foundit.backend.matching.repository.MatchRepository;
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
    private UserRepository userRepository;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private EntityManager entityManager;

    private UUID recipientId;
    private UUID matchId;

    private User saveUser(String email) {
        return userRepository.saveAndFlush(
                User.builder()
                        .email(email)
                        .passwordHash("test-password-hash")
                        .displayName("Test User")
                        .role(UserRole.User)
                        .build()
        );
    }

    private Report saveReport(User author, ReportKind kind) {
        return reportRepository.saveAndFlush(
                Report.builder()
                        .author(author)
                        .kind(kind)
                        .title("Футляр для очков")
                        .description("Чёрный футляр с красной полоской")
                        .category("Аксессуары")
                        .city("Самара")
                        .location("Университет")
                        .occurredAt(OffsetDateTime.parse("2026-10-14T12:00:00Z"))
                        .status(ReportStatus.Open)
                        .build()
        );
    }

    @BeforeEach
    void setUp() {
        User recipient = saveUser("notification-user@example.com");
        User finder = saveUser("notification-finder@example.com");

        Report lostReport = saveReport(recipient, ReportKind.Lost);
        Report foundReport = saveReport(finder, ReportKind.Found);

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

    private Notification newNotification() {
        return Notification.builder()
                .recipient(entityManager.getReference(User.class, recipientId))
                .match(entityManager.getReference(Match.class, matchId))
                .message("Возможное совпадение найдено")
                .build();
    }

    @Test
    @DisplayName("CREATE")
    void shouldCreateNotification() {
        Notification savedNotification =
                notificationRepository.saveAndFlush(newNotification());

        assertThat(savedNotification.getId()).isNotNull();
        assertThat(savedNotification.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("READ")
    void shouldFindById() {
        Notification savedNotification =
                notificationRepository.saveAndFlush(newNotification());

        entityManager.clear();
        Notification fetchedNotification = notificationRepository
                .findById(savedNotification.getId()).orElseThrow();

        assertThat(fetchedNotification)
                .usingRecursiveComparison()
                .ignoringFields("recipient", "match", "createdAt")
                .isEqualTo(savedNotification);
        assertThat(fetchedNotification.getRecipient().getId()).isEqualTo(recipientId);
        assertThat(fetchedNotification.getMatch().getId()).isEqualTo(matchId);
        assertThat(fetchedNotification.isRead()).isFalse();
        assertThat(fetchedNotification.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("UPDATE")
    void shouldMarkAsRead() {
        Notification savedNotification =
                notificationRepository.saveAndFlush(newNotification());

        entityManager.clear();
        Notification fetchedNotification = notificationRepository
                .findById(savedNotification.getId()).orElseThrow();

        fetchedNotification.setRead(true);
        entityManager.flush();

        entityManager.clear();
        Notification updatedNotification = notificationRepository
                .findById(savedNotification.getId()).orElseThrow();

        assertThat(updatedNotification)
                .usingRecursiveComparison()
                .comparingOnlyFields("id", "message", "createdAt")
                .isEqualTo(fetchedNotification);
        assertThat(updatedNotification.getRecipient().getId()).isEqualTo(recipientId);
        assertThat(updatedNotification.getMatch().getId()).isEqualTo(matchId);
        assertThat(updatedNotification.isRead()).isTrue();
    }

    @Test
    @DisplayName("DELETE")
    void shouldDeleteNotification() {
        Notification savedNotification =
                notificationRepository.saveAndFlush(newNotification());

        notificationRepository.deleteById(savedNotification.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(notificationRepository.findById(savedNotification.getId())).isEmpty();
        assertThat(matchRepository.findById(matchId)).isPresent();
        assertThat(userRepository.findById(recipientId)).isPresent();
    }
}