package com.foundit.backend;

import com.foundit.backend.matching.entity.Match;
import com.foundit.backend.matching.entity.MatchStatus;
import com.foundit.backend.matching.repository.MatchRepository;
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

    private User saveUser(String email, UserRole role) {
        return userRepository.saveAndFlush(
                User.builder()
                        .email(email)
                        .passwordHash("test-password-hash")
                        .displayName("Test User")
                        .role(role)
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
        User owner = saveUser("match-owner@example.com", UserRole.User);
        User finder = saveUser("match-finder@example.com", UserRole.User);
        moderatorId = saveUser("match-moderator@example.com", UserRole.Moderator).getId();

        lostReportId = saveReport(owner, ReportKind.Lost).getId();
        foundReportId = saveReport(finder, ReportKind.Found).getId();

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

    @Test
    @DisplayName("CREATE")
    void shouldCreateMatch() {
        Match savedMatch = matchRepository.saveAndFlush(newMatch());

        assertThat(savedMatch.getId()).isNotNull();
        assertThat(savedMatch.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("READ")
    void shouldFindById() {
        Match savedMatch = matchRepository.saveAndFlush(newMatch());

        entityManager.clear();
        Match fetchedMatch = matchRepository.findById(savedMatch.getId()).orElseThrow();

        assertThat(fetchedMatch)
                .usingRecursiveComparison()
                .ignoringFields("lostReport", "foundReport", "reviewedBy", "createdAt")
                .isEqualTo(savedMatch);
        assertThat(fetchedMatch.getLostReport().getId()).isEqualTo(lostReportId);
        assertThat(fetchedMatch.getFoundReport().getId()).isEqualTo(foundReportId);
        assertThat(fetchedMatch.getReviewedBy()).isNull();
        assertThat(fetchedMatch.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("UPDATE")
    void shouldUpdateMatch() {
        Match savedMatch = matchRepository.saveAndFlush(newMatch());

        entityManager.clear();
        Match fetchedMatch = matchRepository.findById(savedMatch.getId()).orElseThrow();

        fetchedMatch.setStatus(MatchStatus.Confirmed);
        entityManager.flush();

        entityManager.clear();
        Match updatedMatch = matchRepository.findById(savedMatch.getId()).orElseThrow();

        assertThat(updatedMatch)
                .usingRecursiveComparison()
                .ignoringFields("lostReport", "foundReport", "reviewedBy", "status")
                .isEqualTo(fetchedMatch);
        assertThat(updatedMatch.getLostReport().getId()).isEqualTo(lostReportId);
        assertThat(updatedMatch.getFoundReport().getId()).isEqualTo(foundReportId);
        assertThat(updatedMatch.getReviewedBy()).isNull();
        assertThat(updatedMatch.getStatus()).isEqualTo(MatchStatus.Confirmed);
    }

    @Test
    @DisplayName("DELETE")
    void shouldDeleteMatch() {
        Match savedMatch = matchRepository.saveAndFlush(newMatch());

        matchRepository.deleteById(savedMatch.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(matchRepository.findById(savedMatch.getId())).isEmpty();
        assertThat(reportRepository.findById(lostReportId)).isPresent();
        assertThat(reportRepository.findById(foundReportId)).isPresent();
        assertThat(userRepository.findById(moderatorId)).isPresent();
    }
}