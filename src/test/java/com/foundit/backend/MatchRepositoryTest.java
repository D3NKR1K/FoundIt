package com.foundit.backend;

import com.foundit.backend.mathing.entity.Match;
import com.foundit.backend.mathing.entity.MatchStatus;
import com.foundit.backend.mathing.repository.MatchRepository;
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
import org.springframework.dao.DataIntegrityViolationException;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = {
        "spring.docker.compose.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true"
})
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import(TestcontainersConfiguration.class)
class MatchRepositoryTest {

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private EntityManager entityManager;

    private UUID lostReportId;
    private UUID foundReportId;
    private UUID moderatorId;

    @BeforeEach
    void setUp() {
        User owner = userRepository.saveAndFlush(
                User.builder()
                        .email("match-owner@example.com")
                        .passwordHash("test-password-hash")
                        .displayName("Owner")
                        .role(UserRole.User)
                        .build()
        );

        User finder = userRepository.saveAndFlush(
                User.builder()
                        .email("match-finder@example.com")
                        .passwordHash("test-password-hash")
                        .displayName("Finder")
                        .role(UserRole.User)
                        .build()
        );

        User moderator = userRepository.saveAndFlush(
                User.builder()
                        .email("match-moderator@example.com")
                        .passwordHash("test-password-hash")
                        .displayName("Moderator")
                        .role(UserRole.Moderator)
                        .build()
        );

        Report lostReport = reportRepository.saveAndFlush(
                Report.builder()
                        .author(owner)
                        .kind(ReportKind.Lost)
                        .title("Потерян футляр")
                        .description("Чёрный футляр для очков")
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
                        .description("Чёрный футляр для очков")
                        .category("Аксессуары")
                        .city("Самара")
                        .location("Университет")
                        .occurredAt(
                                OffsetDateTime.parse("2026-10-14T13:00:00Z")
                        )
                        .status(ReportStatus.Open)
                        .build()
        );

        lostReportId = lostReport.getId();
        foundReportId = foundReport.getId();
        moderatorId = moderator.getId();

        entityManager.clear();
    }

    private Match newMatch() {
        return Match.builder()
                .lostReport(
                        entityManager.getReference(Report.class, lostReportId)
                )
                .foundReport(
                        entityManager.getReference(Report.class, foundReportId)
                )
                .score(90)
                .status(MatchStatus.Pending)
                .build();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    // CREATE
    @Test
    @DisplayName("Create: сохраняет кандидатную пару")
    void shouldCreateMatch() {
        Match saved = matchRepository.saveAndFlush(newMatch());
        UUID matchId = saved.getId();

        assertThat(matchId).isNotNull();

        entityManager.clear();

        Match found = matchRepository.findById(matchId).orElseThrow();

        assertThat(found.getLostReport().getId()).isEqualTo(lostReportId);
        assertThat(found.getFoundReport().getId()).isEqualTo(foundReportId);
        assertThat(found.getScore()).isEqualTo(90);
        assertThat(found.getStatus()).isEqualTo(MatchStatus.Pending);
        assertThat(found.getReviewedBy()).isNull();
        assertThat(found.getReviewedAt()).isNull();
        assertThat(found.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Create: запрещает отрицательную оценку")
    void shouldRejectNegativeScore() {
        Match match = newMatch();
        match.setScore(-1);

        assertThatThrownBy(() -> matchRepository.saveAndFlush(match))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Create: запрещает повторное сохранение той же пары")
    void shouldRejectDuplicatePair() {
        matchRepository.saveAndFlush(newMatch());
        entityManager.clear();

        assertThatThrownBy(() ->
                matchRepository.saveAndFlush(newMatch())
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Create: запрещает ссылаться на одну заявку с обеих сторон")
    void shouldRejectSameReportOnBothSides() {
        Match match = newMatch();

        match.setFoundReport(
                entityManager.getReference(Report.class, lostReportId)
        );

        assertThatThrownBy(() -> matchRepository.saveAndFlush(match))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // READ
    @Test
    @DisplayName("Read: находит пару по id")
    void shouldFindById() {
        Match saved = matchRepository.saveAndFlush(newMatch());
        UUID matchId = saved.getId();

        entityManager.clear();

        Match found = matchRepository.findById(matchId).orElseThrow();

        assertThat(found.getId()).isEqualTo(matchId);
        assertThat(found.getScore()).isEqualTo(90);
    }

    @Test
    @DisplayName("Read: неизвестный id возвращает пустой результат")
    void shouldReturnEmptyForUnknownId() {
        assertThat(matchRepository.findById(UUID.randomUUID()))
                .isEmpty();
    }

    @Test
    @DisplayName("Read: список содержит сохранённую пару")
    void shouldFindAllMatches() {
        Match saved = matchRepository.saveAndFlush(newMatch());
        UUID matchId = saved.getId();

        entityManager.clear();

        assertThat(matchRepository.findAll())
                .extracting(Match::getId)
                .contains(matchId);
    }

    // UPDATE
    @Test
    @DisplayName("Update: сохраняет решение модератора и новую оценку")
    void shouldUpdateMatch() {
        Match saved = matchRepository.saveAndFlush(newMatch());
        UUID matchId = saved.getId();

        entityManager.clear();

        Match match = matchRepository.findById(matchId).orElseThrow();
        var originalCreatedAt = match.getCreatedAt();

        OffsetDateTime reviewedAt =
                OffsetDateTime.parse("2026-10-14T15:00:00Z");

        match.setScore(95);
        match.setStatus(MatchStatus.Confirmed);
        match.setReviewedBy(
                entityManager.getReference(User.class, moderatorId)
        );
        match.setReviewedAt(reviewedAt);

        matchRepository.saveAndFlush(match);
        entityManager.clear();

        Match updated = matchRepository.findById(matchId).orElseThrow();

        assertThat(updated.getScore()).isEqualTo(95);
        assertThat(updated.getStatus()).isEqualTo(MatchStatus.Confirmed);
        assertThat(updated.getReviewedBy().getId()).isEqualTo(moderatorId);
        assertThat(updated.getReviewedAt().toInstant())
                .isEqualTo(reviewedAt.toInstant());
        assertThat(updated.getCreatedAt()).isEqualTo(originalCreatedAt);
        assertThat(updated.getLostReport().getId()).isEqualTo(lostReportId);
        assertThat(updated.getFoundReport().getId()).isEqualTo(foundReportId);
    }

    @Test
    @DisplayName("Update: сохраняет отклонение пары")
    void shouldRejectMatch() {
        Match saved = matchRepository.saveAndFlush(newMatch());
        UUID matchId = saved.getId();

        entityManager.clear();

        Match match = matchRepository.findById(matchId).orElseThrow();

        match.setStatus(MatchStatus.Rejected);
        match.setReviewedBy(
                entityManager.getReference(User.class, moderatorId)
        );
        match.setReviewedAt(
                OffsetDateTime.parse("2026-10-14T15:00:00Z")
        );

        matchRepository.saveAndFlush(match);
        entityManager.clear();

        Match updated = matchRepository.findById(matchId).orElseThrow();

        assertThat(updated.getStatus()).isEqualTo(MatchStatus.Rejected);
        assertThat(updated.getReviewedBy().getId()).isEqualTo(moderatorId);
        assertThat(updated.getReviewedAt()).isNotNull();
    }

    // DELETE
    @Test
    @DisplayName("Delete: удаляет пару без удаления связанных заявок")
    void shouldDeleteMatch() {
        Match saved = matchRepository.saveAndFlush(newMatch());
        UUID matchId = saved.getId();

        entityManager.clear();

        matchRepository.deleteById(matchId);
        flushAndClear();

        assertThat(matchRepository.findById(matchId)).isEmpty();
        assertThat(reportRepository.findById(lostReportId)).isPresent();
        assertThat(reportRepository.findById(foundReportId)).isPresent();
        assertThat(userRepository.findById(moderatorId)).isPresent();
    }

    @Test
    @DisplayName("Delete: неизвестный id не изменяет количество пар")
    void shouldIgnoreUnknownIdOnDelete() {
        long countBefore = matchRepository.count();

        matchRepository.deleteById(UUID.randomUUID());
        flushAndClear();

        assertThat(matchRepository.count()).isEqualTo(countBefore);
    }
}