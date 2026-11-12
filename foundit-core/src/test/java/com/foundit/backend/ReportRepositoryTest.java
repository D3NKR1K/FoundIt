package com.foundit.backend;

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
class ReportRepositoryTest {

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private User author;

    @BeforeEach
    void setUp() {
        author = userRepository.saveAndFlush(
                User.builder()
                        .email("test@test.com")
                        .passwordHash("0".repeat(100))
                        .displayName("Test User")
                        .role(UserRole.User)
                        .build()
        );
    }

    private Report newReport() {
        return Report.builder()
                .author(author)
                .kind(ReportKind.Lost)
                .title("Футляр для очков")
                .description("Чёрный футляр с красной полоской")
                .category("Аксессуары")
                .city("Самара")
                .location("Около университета")
                .occurredAt(OffsetDateTime.parse("2026-10-14T12:00:00Z"))
                .status(ReportStatus.Open)
                .build();
    }

    @Test
    @DisplayName("CREATE")
    void shouldCreateReport() {
        Report savedReport = reportRepository.saveAndFlush(newReport());

        assertThat(savedReport.getId()).isNotNull();
        assertThat(savedReport.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("READ")
    void shouldFindById() {
        Report savedReport = reportRepository.saveAndFlush(newReport());

        entityManager.clear();
        Report fetchedReport = reportRepository.findById(savedReport.getId()).orElseThrow();

        assertThat(fetchedReport)
                .usingRecursiveComparison()
                .ignoringFields("author", "keywords", "createdAt")
                .isEqualTo(savedReport);
        assertThat(fetchedReport.getAuthor().getId())
                .isEqualTo(savedReport.getAuthor().getId());
        assertThat(fetchedReport.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("UPDATE")
    void shouldUpdateReport() {
        Report savedReport = reportRepository.saveAndFlush(newReport());

        entityManager.clear();
        Report fetchedReport = reportRepository.findById(savedReport.getId()).orElseThrow();

        fetchedReport.setStatus(ReportStatus.Matched);
        entityManager.flush();

        entityManager.clear();
        Report updatedReport = reportRepository.findById(savedReport.getId()).orElseThrow();

        assertThat(updatedReport)
                .usingRecursiveComparison()
                .ignoringFields("author", "keywords", "status", "createdAt")
                .isEqualTo(fetchedReport);
        assertThat(updatedReport.getAuthor().getId()).isEqualTo(fetchedReport.getAuthor().getId());
        assertThat(updatedReport.getStatus()).isEqualTo(ReportStatus.Matched);
        assertThat(updatedReport.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("DELETE")
    void shouldDeleteReport() {
        Report savedReport = reportRepository.saveAndFlush(newReport());
        UUID reportId = savedReport.getId();

        reportRepository.deleteById(reportId);
        entityManager.flush();
        entityManager.clear();

        assertThat(reportRepository.findById(reportId)).isEmpty();
        assertThat(userRepository.findById(author.getId())).isPresent();
    }
}