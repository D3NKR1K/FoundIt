package com.foundit.backend.report.service;

import com.foundit.backend.common.dto.PageResponseDto;
import com.foundit.backend.exception.*;
import com.foundit.backend.keyword.entity.Keyword;
import com.foundit.backend.keyword.service.KeywordService;
import com.foundit.backend.matching.entity.Match;
import com.foundit.backend.matching.entity.MatchStatus;
import com.foundit.backend.matching.grpc.MatchRequest;
import com.foundit.backend.matching.grpc.MatchResult;
import com.foundit.backend.matching.grpc.MatchingGrpcClient;
import com.foundit.backend.matching.repository.MatchRepository;
import com.foundit.backend.report.dto.AuthorDto;
import com.foundit.backend.report.dto.CreateReportRequestDto;
import com.foundit.backend.report.dto.ReportResponseDto;
import com.foundit.backend.report.dto.UpdateReportRequestDto;
import com.foundit.backend.report.entity.Report;
import com.foundit.backend.report.entity.ReportKind;
import com.foundit.backend.report.entity.ReportStatus;
import com.foundit.backend.report.repository.ReportRepository;
import com.foundit.backend.user.entity.User;
import com.foundit.backend.user.entity.UserRole;
import com.google.protobuf.Timestamp;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportRepository reportRepository;
    private final MatchRepository matchRepository;
    private final KeywordService keywordService;
    private final MatchingGrpcClient matchingGrpcClient;

    @Transactional
    public ReportResponseDto create(User currentUser, CreateReportRequestDto request) {
        log.info("Создание заявки. Author ID: {}, Kind: {}, Title: '{}', Category: '{}', City: '{}'",
                currentUser.getId(), request.kind(), request.title(), request.category(), request.city());

        Report report = Report.builder()
                .author(currentUser)
                .kind(request.kind())
                .title(request.title())
                .description(request.description())
                .category(request.category())
                .city(request.city())
                .location(request.location())
                .occurredAt(request.occurredAt())
                .status(ReportStatus.Open)
                .keywords(keywordService.resolveKeywords(request.keywords()))
                .build();

            Report savedReport = reportRepository.save(report);
        log.info("Заявка успешно сохранена. Report ID: {}", savedReport.getId());

        ReportKind oppositeKind = (report.getKind() == ReportKind.Lost)
                ? ReportKind.Found
                : ReportKind.Lost;

        List<Report> candidates = reportRepository.findAllByKindAndCategoryAndCity(
                oppositeKind,
                report.getCategory(),
                report.getCity()
        );

        log.debug("Найдено {} кандидатов для матчинга (Kind: {}, Category: '{}', City: '{}')",
                candidates.size(), oppositeKind, report.getCategory(), report.getCity());

        if (!candidates.isEmpty()) {
            Map<UUID, Report> candidateMap = candidates.stream().collect(Collectors.toMap(Report::getId, c -> c));

            com.foundit.backend.matching.grpc.Report.Builder sourceBuilder = com.foundit.backend.matching.grpc.Report.newBuilder()
                    .setId(savedReport.getId().toString())
                    .setKind(mapToProtoKind(savedReport.getKind()))
                    .setTitle(savedReport.getTitle())
                    .setDescription(savedReport.getDescription())
                    .setLocation(savedReport.getLocation())
                    .setOccurredAt(convertToTimestamp(savedReport.getOccurredAt()))
                    .addAllKeywords(savedReport.getKeywords().stream()
                            .map(Keyword::getName).toList());

            MatchRequest.Builder requestBuilder = MatchRequest.newBuilder()
                    .setSourceReport(sourceBuilder.build());

            for (Report candidate : candidates) {
                com.foundit.backend.matching.grpc.Report.Builder candidateBuilder = com.foundit.backend.matching.grpc.Report.newBuilder()
                        .setId(candidate.getId().toString())
                        .setKind(mapToProtoKind(candidate.getKind()))
                        .setTitle(candidate.getTitle())
                        .setDescription(candidate.getDescription())
                        .setLocation(candidate.getLocation())
                        .setOccurredAt(convertToTimestamp(candidate.getOccurredAt()))
                        .addAllKeywords(candidate.getKeywords().stream()
                                .map(Keyword::getName).toList());

                requestBuilder.addCandidateReports(candidateBuilder.build());
            }

            log.debug("Вызов gRPC матчинга для Report ID: {} с {} кандидатами",
                    savedReport.getId(), candidates.size());

            List<MatchResult> matches;
            try {
                matches = matchingGrpcClient.matchReports(requestBuilder.build());
            } catch (Exception e) {
                log.error("Ошибка при вызове gRPC матчинга для Report ID: {}", savedReport.getId(), e);
                throw e;
            }

            log.info("gRPC матчинг вернул {} совпадений для Report ID: {}", matches.size(), savedReport.getId());

            for (MatchResult result : matches) {
                UUID candidateId = UUID.fromString(result.getCandidateReportId());

                Report candidateReport = candidateMap.get(candidateId);

//                Report candidateReport = reportRepository.findById(UUID.fromString(result.getCandidateReportId()))
//                        .orElseThrow(() -> {
//                            log.error("Кандидат из gRPC не найден в БД. Candidate ID: {}", result.getCandidateReportId());
//                            return new NotFoundException("Заявка кандидата не найдена");
//                        });

                Report lostReport = savedReport.getKind() == ReportKind.Lost ? savedReport : candidateReport;
                Report foundReport = savedReport.getKind() == ReportKind.Found ? savedReport : candidateReport;

                Match match = Match.builder()
                        .lostReport(lostReport)
                        .foundReport(foundReport)
                        .score(result.getScore())
                        .status(MatchStatus.Pending)
                        .build();

                matchRepository.save(match);
                log.debug("Создано совпадение. LostReport ID: {}, FoundReport ID: {}, Score: {}",
                        lostReport.getId(), foundReport.getId(), result.getScore());
            }
        } else {
            log.debug("Кандидатов для матчинга не найдено, gRPC не вызывается. Report ID: {}", savedReport.getId());
        }

        return toResponse(savedReport);
    }

    @Transactional(readOnly = true)
    public PageResponseDto<ReportResponseDto> getMyReports(User currentUser, Pageable pageable) {
        log.debug("Запрос списка заявок пользователя. User ID: {}, Page: {}, Size: {}",
                currentUser.getId(), pageable.getPageNumber(), pageable.getPageSize());

        UUID userId = currentUser.getId();
        Page<Report> page = reportRepository.findByAuthor_Id(userId, pageable);

        log.debug("Найдено {} заявок для User ID: {} (всего элементов: {})",
                page.getNumberOfElements(), userId, page.getTotalElements());

        return PageResponseDto.of(page.map(this::toResponse));
    }

    @Transactional
    public ReportResponseDto update(User currentUser, UUID id, UpdateReportRequestDto request) {
        log.info("Обновление заявки. User ID: {}, Report ID: {}", currentUser.getId(), id);

        Report report = findReport(id);

        boolean isAuthor = report.getAuthor().getId().equals(currentUser.getId());
        if (!isAuthor) {
            log.warn("Отказ в обновлении заявки {}: пользователь {} не является автором", id, currentUser.getId());
            throw new ForbiddenException("Только автор может редактировать заявку");
        }
        if (report.getStatus() != ReportStatus.Open) {
            log.warn("Отказ в обновлении заявки {}: статус {} не позволяет редактирование", id, report.getStatus());
            throw new ConflictException(
                    "Невозможно редактировать заявку: статус - " + report.getStatus() + ", разрешено редактировать только открытые заявки"
            );
        }

        if (request.title() != null && !request.title().isNull()) {
            String newTitle = request.title().asString().trim();
            if (newTitle.isEmpty() || newTitle.length() > 50) {
                throw new InvalidQueryParameterException("Название должно быть от 1 до 50 символов");
            }
            report.setTitle(newTitle.trim());
            log.debug("Обновлено поле title для Report ID: {} -> '{}'", id, newTitle);
        }

        if (request.description() != null) {
            report.setDescription(request.description().asString());
            log.debug("Обновлено поле description для Report ID: {}", id);
        }

        if (request.category() != null && !request.category().isNull()) {
            String newCategory = request.category().asString().trim();
            if (newCategory.isEmpty() || newCategory.length() > 50) {
                throw new InvalidQueryParameterException("Категория должна быть от 1 до 50 символов");
            }
            report.setCategory(newCategory.trim());
            log.debug("Обновлено поле category для Report ID: {} -> '{}'", id, newCategory);
        }

        if (request.city() != null && !request.city().isNull()) {
            String newCity = request.city().asString().trim();
            if (newCity.isEmpty() || newCity.length() > 120) {
                throw new InvalidQueryParameterException("Название города должно быть от 1 до 120 символов");
            }
            report.setCity(newCity.trim());
            log.debug("Обновлено поле city для Report ID: {} -> '{}'", id, newCity);
        }

        if (request.location() != null && !request.location().isNull()) {
            String newLocation = request.location().asString().trim();
            if (newLocation.isEmpty() || newLocation.length() > 50) {
                throw new InvalidQueryParameterException("Локация должна быть от 1 до 255 символов");
            }
            report.setLocation(newLocation.trim());
            log.debug("Обновлено поле location для Report ID: {} -> '{}'", id, newLocation);
        }

        if (request.occurredAt() != null) {
            OffsetDateTime parsed = OffsetDateTime.parse(request.occurredAt().asString());
            if (parsed.isAfter(OffsetDateTime.now())) {
                throw new InvalidQueryParameterException("Дата обнаружения должна быть в прошлом времени");
            }
            report.setOccurredAt(parsed);
            log.debug("Обновлено поле occurredAt для Report ID: {} -> {}", id, parsed);
        }

        if (request.keywords() != null) {
            ObjectMapper mapper = new ObjectMapper();
            report.getKeywords().clear();
            report.getKeywords().addAll(keywordService.resolveKeywords(mapper.treeToValue(
                    request.keywords().asArray(),
                    mapper.getTypeFactory().constructCollectionType(List.class, String.class)
            )));
            log.debug("Обновлено поле keywords для Report ID: {}", id);
        }

        Report saved = reportRepository.save(report);
        log.info("Заявка успешно обновлена. Report ID: {}", saved.getId());

        return toResponse(saved);
    }

    @Transactional
    public void delete(User currentUser, UUID id) {
        log.info("Удаление заявки. User ID: {}, Report ID: {}", currentUser.getId(), id);

        Report report = findReport(id);

        boolean isAuthor = report.getAuthor().getId().equals(currentUser.getId());
        boolean isModerator = currentUser.getRole().equals(UserRole.Moderator);

        if (!isAuthor && !isModerator) {
            log.warn("Отказ в удалении заявки {}: пользователь {} не автор и не модератор", id, currentUser.getId());
            throw new ForbiddenException("Только автор или модератор может удалить заявку");
        }

        int matchCount = matchRepository.countByReportId(id);
        if (matchCount > 0) {
            log.warn("Отказ в удалении заявки {}: найдено {} связанных матчей", id, matchCount);
            throw new ConflictException(
                    "Невозможно удалить заявку: " + matchCount + " заявок ссылается на нее"
            );
        }

        reportRepository.delete(report);
        log.info("Заявка успешно удалена. Report ID: {}, by User ID: {}", id, currentUser.getId());
    }

    @Transactional
    public ReportResponseDto updateStatus(User currentUser, UUID id, ReportStatus newStatus) {
        log.info("Смена статуса заявки. User ID: {}, Report ID: {}, New Status: {}",
                currentUser.getId(), id, newStatus);

        Report report = findReport(id);

        boolean isAuthor = report.getAuthor().getId().equals(currentUser.getId());
        boolean isModerator = currentUser.getRole().equals(UserRole.Moderator);

        if (!isAuthor && !isModerator) {
            log.warn("Отказ в смене статуса заявки {}: пользователь {} не имеет прав", id, currentUser.getId());
            throw new ForbiddenException("Только автор или модератор может изменить статус заявки");
        }

        if (report.getStatus() != ReportStatus.Open) {
            log.warn("Отказ в смене статуса заявки {}: текущий статус {}", id, report.getStatus());
            throw new ConflictException(
                    "Разрешено изменять статус только у открытых заявок, текущий статус: " + report.getStatus()
            );
        }

        if (newStatus != ReportStatus.Closed) {
            log.warn("Отказ в смене статуса заявки {}: запрошен недопустимый статус {}", id, newStatus);
            throw new WrongStatusException(
                    "Разрешен только статус Closed, получен: " + newStatus
            );
        }

        ReportStatus oldStatus = report.getStatus();
        report.setStatus(newStatus);
        Report saved = reportRepository.save(report);

        log.info("Статус заявки изменен. Report ID: {}, Old: {}, New: {}, By User ID: {}",
                saved.getId(), oldStatus, newStatus, currentUser.getId());

        return toResponse(saved);
    }

    private Report findReport(UUID id) {
        return reportRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Заявка не найдена. Report ID: {}", id);
                    return new NotFoundException("Заявка не найдена: " + id);
                });
    }

    private ReportResponseDto toResponse(Report r) {
        return new ReportResponseDto(
                r.getId(),
                r.getKind(),
                r.getTitle(),
                r.getDescription(),
                r.getCategory(),
                r.getCity(),
                r.getLocation(),
                r.getOccurredAt(),
                r.getStatus(),
                r.getCreatedAt(),
                new AuthorDto(r.getAuthor().getId(), r.getAuthor().getDisplayName()),
                r.getKeywords().stream().map(Keyword::getName).toList()
        );
    }

    private com.foundit.backend.matching.grpc.ReportKind mapToProtoKind(ReportKind domainKind) {
        String kindStr = domainKind.toString().toUpperCase();
        if (kindStr.equals("LOST")) return com.foundit.backend.matching.grpc.ReportKind.LOST;
        if (kindStr.equals("FOUND")) return com.foundit.backend.matching.grpc.ReportKind.FOUND;

        return com.foundit.backend.matching.grpc.ReportKind.UNKNOWN;
    }

    private Timestamp convertToTimestamp(OffsetDateTime dateTime) {
        return Timestamp.newBuilder()
                .setSeconds(dateTime.toEpochSecond())
                .setNanos(dateTime.getNano())
                .build();
    }
}