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
                        .id(null)
                        .email("report-author@example.com")
                        .passwordHash("test-password-hash")
                        .displayName("Report Author")
                        .role(UserRole.User)
                        .createdAt(null)
                        .build()
        );
    }

    private Report newReport(ReportKind kind) {
        return Report.builder()
                .author(author)
                .kind(kind)
                .title("Футляр для очков")
                .description("Чёрный футляр с красной полоской")
                .category("Аксессуары")
                .city("Самара")
                .location("Около университета")
                .occurredAt(OffsetDateTime.parse("2026-10-14T12:00:00Z"))
                .status(ReportStatus.Open)
                .build();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("Create: сохраняет заявку со всеми обязательными полями")
    void shouldCreateReport() {
        Report saved = reportRepository.saveAndFlush(
                newReport(ReportKind.Lost)
        );

        UUID reportId = saved.getId();
        UUID authorId = author.getId();

        assertThat(reportId).isNotNull();

        entityManager.clear();

        Report found = reportRepository.findById(reportId).orElseThrow();

        assertThat(found.getAuthor().getId()).isEqualTo(authorId);
        assertThat(found.getKind()).isEqualTo(ReportKind.Lost);
        assertThat(found.getStatus()).isEqualTo(ReportStatus.Open);
        assertThat(found.getTitle()).isEqualTo("Футляр для очков");
        assertThat(found.getDescription())
                .isEqualTo("Чёрный футляр с красной полоской");
        assertThat(found.getCategory()).isEqualTo("Аксессуары");
        assertThat(found.getCity()).isEqualTo("Самара");
        assertThat(found.getLocation()).isEqualTo("Около университета");
        assertThat(found.getOccurredAt())
                .isEqualTo(OffsetDateTime.parse("2026-10-14T12:00:00Z"));
        assertThat(found.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Create: сохраняет тип Found")
    void shouldPersistFoundKind() {
        Report saved = reportRepository.saveAndFlush(
                newReport(ReportKind.Found)
        );

        entityManager.clear();

        Report found = reportRepository.findById(saved.getId())
                .orElseThrow();

        assertThat(found.getKind()).isEqualTo(ReportKind.Found);
    }

    @Test
    @DisplayName("Create: не допускает заявку без заголовка")
    void shouldRejectNullTitle() {
        Report report = newReport(ReportKind.Lost);
        report.setTitle(null);

        assertThatThrownBy(() -> reportRepository.saveAndFlush(report))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Read: находит заявку по id")
    void shouldFindById() {
        Report saved = reportRepository.saveAndFlush(
                newReport(ReportKind.Lost)
        );

        entityManager.clear();

        assertThat(reportRepository.findById(saved.getId()))
                .isPresent();
    }

    @Test
    @DisplayName("Read: для неизвестного id возвращает пустой результат")
    void shouldReturnEmptyForUnknownId() {
        assertThat(reportRepository.findById(UUID.randomUUID()))
                .isEmpty();
    }

    @Test
    @DisplayName("Read: возвращает сохранённые заявки")
    void shouldFindAllReports() {
        Report lost = reportRepository.saveAndFlush(
                newReport(ReportKind.Lost)
        );
        Report found = reportRepository.saveAndFlush(
                newReport(ReportKind.Found)
        );

        entityManager.clear();

        assertThat(reportRepository.findAll())
                .extracting(Report::getId)
                .contains(lost.getId(), found.getId());
    }

    @Test
    @DisplayName("Update: изменяет описание, место и статус заявки")
    void shouldUpdateReport() {
        Report saved = reportRepository.saveAndFlush(
                newReport(ReportKind.Lost)
        );

        entityManager.clear();

        Report report = reportRepository.findById(saved.getId())
                .orElseThrow();

        var originalCreatedAt = report.getCreatedAt();
        UUID originalAuthorId = report.getAuthor().getId();

        report.setTitle("Уточнённое название");
        report.setDescription("Уточнённое описание");
        report.setLocation("Около главного входа");
        report.setStatus(ReportStatus.Matched);

        reportRepository.saveAndFlush(report);
        entityManager.clear();

        Report updated = reportRepository.findById(saved.getId())
                .orElseThrow();

        assertThat(updated.getTitle()).isEqualTo("Уточнённое название");
        assertThat(updated.getDescription()).isEqualTo("Уточнённое описание");
        assertThat(updated.getLocation()).isEqualTo("Около главного входа");
        assertThat(updated.getStatus()).isEqualTo(ReportStatus.Matched);
        assertThat(updated.getAuthor().getId()).isEqualTo(originalAuthorId);
        assertThat(updated.getCreatedAt()).isEqualTo(originalCreatedAt);
    }

    @Test
    @DisplayName("Delete: удаляет заявку без зависимых записей")
    void shouldDeleteReport() {
        Report saved = reportRepository.saveAndFlush(
                newReport(ReportKind.Lost)
        );

        UUID reportId = saved.getId();
        UUID authorId = author.getId();

        entityManager.clear();

        reportRepository.deleteById(reportId);
        flushAndClear();

        assertThat(reportRepository.findById(reportId)).isEmpty();
        assertThat(userRepository.findById(authorId)).isPresent();
    }

    @Test
    @DisplayName("Delete: неизвестный id не изменяет количество заявок")
    void shouldIgnoreUnknownIdOnDelete() {
        long countBefore = reportRepository.count();

        reportRepository.deleteById(UUID.randomUUID());
        flushAndClear();

        assertThat(reportRepository.count()).isEqualTo(countBefore);
    }
}