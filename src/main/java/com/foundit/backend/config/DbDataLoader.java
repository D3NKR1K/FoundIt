package com.foundit.backend.config;

import com.foundit.backend.keyword.entity.Keyword;
import com.foundit.backend.keyword.repository.KeywordRepository;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class DbDataLoader implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ReportRepository reportRepository;
    private final KeywordRepository keywordRepository;
    private final MatchRepository matchRepository;
    private final NotificationRepository notificationRepository;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        log.info("--- Полная демонстрация CRUD ---");

        // CREATE
        log.info("--- CREATE ---");

        User owner = userRepository.save(User.builder()
                .email("user@example.com")
                .passwordHash("hash_user")
                .displayName("User")
                .role(UserRole.User)
                .build());
        log.info("Пользователь создан: id={}, email={}", owner.getId(), owner.getEmail());

        User moderator = userRepository.save(User.builder()
                .email("moder@example.com")
                .passwordHash("hash_moder")
                .displayName("Moderator")
                .role(UserRole.Moderator)
                .build());
        log.info("Модератор создан: id={}, email={}", moderator.getId(), moderator.getEmail());

        Keyword kwPhone = keywordRepository.save(Keyword.builder().name("Телефон").build());
        Keyword kwWallet = keywordRepository.save(Keyword.builder().name("Кошелек").build());
        Keyword kwKeys = keywordRepository.save(Keyword.builder().name("Ключи").build());
        log.info("Ключевые слова созданы: {}, {}, {}",
                kwPhone.getName(), kwWallet.getName(), kwKeys.getName());

        Report lostReport = reportRepository.save(Report.builder()
                .author(owner)
                .kind(ReportKind.Lost)
                .title("Потерял Iphone 20")
                .description("Черный Iphone 20 с розовым чехлом, потерял на Ленинградке")
                .category("Электроника")
                .city("Самара")
                .location("Ленинградская улица")
                .occurredAt(OffsetDateTime.now().minusDays(1))
                .status(ReportStatus.Open)
                .keywords(Set.of(kwPhone))
                .build());
        log.info("Заявка о потере создана: id={}, title={}", lostReport.getId(), lostReport.getTitle());

        Report foundReport = reportRepository.save(Report.builder()
                .author(moderator)
                .kind(ReportKind.Found)
                .title("Нашел Iphone 20")
                .description("Черный Iphone 20 с розовым чехлом. Нашел разбитый на лавочке")
                .category("Электроника")
                .city("Самара")
                .location("Ленинградская улица")
                .occurredAt(OffsetDateTime.now())
                .status(ReportStatus.Open)
                .keywords(Set.of(kwPhone))
                .build());
        log.info("Заявка о находке создана: id={}, title={}", foundReport.getId(), foundReport.getTitle());

        Match match = matchRepository.save(Match.builder()
                .lostReport(lostReport)
                .foundReport(foundReport)
                .score(95)
                .status(MatchStatus.Pending)
                .build());
        log.info("Совпадение создано: id={}, score={}", match.getId(), match.getScore());

        Notification notification = notificationRepository.save(Notification.builder()
                .recipient(owner)
                .match(match)
                .message("Потенциальная находка по вашей потере!")
                .build());
        log.info("Уведомление создано: id={}", notification.getId());


        // READ
        log.info("--- READ ---");
        Optional<User> foundUser = userRepository.findByEmail("user@example.com");
        foundUser.ifPresent(u -> log.info("Найден пользователь по email: {}", u.getDisplayName()));

        Optional<Keyword> foundKeyword = keywordRepository.findByName("Телефон");
        foundKeyword.ifPresent(k -> log.info("Найдено ключевое слово по названию: {}", k.getName()));

        var allReports = reportRepository.findAll();
        log.info("Всего заявок в БД: {}", allReports.size());
        allReports.forEach(r -> log.info("   → [{}] {} (Статус={})", r.getKind(), r.getTitle(), r.getStatus()));

        var pendingMatches = matchRepository.findByStatus(MatchStatus.Pending);
        log.info("Совпадения в статусе pending: {}", pendingMatches.size());

        // UPDATE
        log.info("--- UPDATE ---");
        lostReport.setStatus(ReportStatus.Matched);
        lostReport.setDescription("UPD: Черный Iphone 20 с белым чехлом");
        log.info("Заявка о потере обновлена: status={}, описание обновлено",
                lostReport.getStatus());

        match.setStatus(MatchStatus.Confirmed);
        match.setScore(98);
        match.setReviewedBy(moderator);
        match.setReviewedAt(OffsetDateTime.now());
        log.info("Совпадение обновлено: status={}, score={}, reviewedBy={}",
                match.getStatus(), match.getScore(), match.getReviewedBy().getDisplayName());

        notification.setRead(true);
        notification.setMessage("Совпадение подтверждено! Пожалуйста, свяжитесь с нашедшим");
        log.info("Уведомление обновлено: isRead={}", notification.isRead());

        Report reloaded = reportRepository.findById(lostReport.getId()).orElseThrow();
        log.info("Перечитываем из БД: status={} (ожидаем Matched)", reloaded.getStatus());

        // DELETE
        log.info("--- DELETE ---");
        log.info("До удаления -> notifications={}, matches={}, reports={}, keywords={}, users={}",
                notificationRepository.count(),
                matchRepository.count(),
                reportRepository.count(),
                keywordRepository.count(),
                userRepository.count());

        notificationRepository.delete(notification);
        log.info("Уведомление удалено");

        matchRepository.delete(match);
        log.info("Совпадение удалено");

        reportRepository.delete(lostReport);
        reportRepository.delete(foundReport);
        log.info("Заявки удалены");

        keywordRepository.deleteAll();
        log.info("Ключевые слова удалены");

        userRepository.delete(owner);
        userRepository.delete(moderator);
        log.info("Пользователи удалены");

        log.info("После удаления -> notifications={}, matches={}, reports={}, keywords={}, users={}",
                notificationRepository.count(),
                matchRepository.count(),
                reportRepository.count(),
                keywordRepository.count(),
                userRepository.count());

        log.info("--- Демонстрация CRUD завершена ---");
    }
}
