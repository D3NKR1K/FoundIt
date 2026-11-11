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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportRepository reportRepository;
    private final MatchRepository matchRepository;
    private final KeywordService keywordService;
    private final MatchingGrpcClient matchingGrpcClient;

    @Transactional
    public ReportResponseDto create(User currentUser, CreateReportRequestDto request) {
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

        ReportKind oppositeKind = (report.getKind() == ReportKind.Lost)
                ? ReportKind.Found
                : ReportKind.Lost;

        List<Report> candidates = reportRepository.findAllByKindAndCategoryAndCity(
                oppositeKind,
                report.getCategory(),
                report.getCity()
        );

        if (!candidates.isEmpty()) {
            com.foundit.backend.matching.grpc.Report.Builder sourceBuilder = com.foundit.backend.matching.grpc.Report.newBuilder()
                    .setId(report.getId().toString())
                    .setKind(mapToProtoKind(report.getKind()))
                    .setTitle(report.getTitle())
                    .setDescription(report.getDescription())
                    .setLocation(report.getLocation())
                    .setOccurredAt(convertToTimestamp(report.getOccurredAt()))
                    .addAllKeywords(report.getKeywords().stream()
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

            List<MatchResult> matches = matchingGrpcClient.matchReports(requestBuilder.build());

            for (MatchResult result : matches) {
                Report candidateReport = reportRepository.findById(UUID.fromString(result.getCandidateReportId()))
                        .orElseThrow(() -> new NotFoundException("Заявка кандидата не найдена"));

                Report lostReport = report.getKind() == ReportKind.Lost ? report : candidateReport;
                Report foundReport = report.getKind() == ReportKind.Found ? report : candidateReport;

                Match match = Match.builder()
                        .lostReport(lostReport)
                        .foundReport(foundReport)
                        .score(result.getScore())
                        .status(MatchStatus.Pending)
                        .build();

                matchRepository.save(match);
            }
        }

        return toResponse(savedReport);
    }

    @Transactional(readOnly = true)
    public PageResponseDto<ReportResponseDto> getMyReports(User currentUser, Pageable pageable) {
        UUID userId = currentUser.getId();
        Page<Report> page = reportRepository.findByAuthor_Id(userId, pageable);
        return PageResponseDto.of(page.map(this::toResponse));
    }

    @Transactional
    public ReportResponseDto update(User currentUser, UUID id, UpdateReportRequestDto request) {
        Report report = findReport(id);

        boolean isAuthor = report.getAuthor().getId().equals(currentUser.getId());
        if (!isAuthor) {
            throw new ForbiddenException("Только автор может редактировать заявку");
        }
        if (report.getStatus() != ReportStatus.Open) {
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
        }

        if (request.description() != null) {
            report.setDescription(request.description().asString());
        }

        if (request.category() != null && !request.category().isNull()) {
            String newCategory = request.category().asString().trim();
            if (newCategory.isEmpty() || newCategory.length() > 50) {
                throw new InvalidQueryParameterException("Категория должна быть от 1 до 50 символов");
            }
            report.setCategory(newCategory.trim());
        }

        if (request.city() != null && !request.city().isNull()) {
            String newCity = request.city().asString().trim();
            if (newCity.isEmpty() || newCity.length() > 120) {
                throw new InvalidQueryParameterException("Название города должно быть от 1 до 120 символов");
            }
            report.setCity(newCity.trim());
        }

        if (request.location() != null && !request.location().isNull()) {
            String newLocation = request.location().asString().trim();
            if (newLocation.isEmpty() || newLocation.length() > 50) {
                throw new InvalidQueryParameterException("Локация должна быть от 1 до 255 символов");
            }
            report.setLocation(newLocation.trim());
        }

        if (request.occurredAt() != null) {
            OffsetDateTime parsed = OffsetDateTime.parse(request.occurredAt().asString());
            if (parsed.isAfter(OffsetDateTime.now())) {
                throw new InvalidQueryParameterException("Дата обнаружения должна быть в прошлом времени");
            }
            report.setOccurredAt(parsed);
        }

        if (request.keywords() != null) {
            ObjectMapper mapper = new ObjectMapper();
            report.getKeywords().clear();
            report.getKeywords().addAll(keywordService.resolveKeywords(mapper.treeToValue(
                    request.keywords().asArray(),
                    mapper.getTypeFactory().constructCollectionType(List.class, String.class)
            )));
        }

        return toResponse(reportRepository.save(report));
    }

    @Transactional
    public void delete(User currentUser, UUID id) {
        Report report = findReport(id);

        boolean isAuthor = report.getAuthor().getId().equals(currentUser.getId());
        boolean isModerator = currentUser.getRole().equals(UserRole.Moderator);

        if (!isAuthor && !isModerator) {
            throw new ForbiddenException("Только автор или модератор может удалить заявку");
        }

        int matchCount = matchRepository.countByReportId(id);
        if (matchCount > 0) {
            throw new ConflictException(
                    "Невозможно удалить заявку: " + matchCount + " заявок ссылается на нее"
            );
        }

        reportRepository.delete(report);
    }

    @Transactional
    public ReportResponseDto updateStatus(User currentUser, UUID id, ReportStatus newStatus) {
        Report report = findReport(id);

        boolean isAuthor = report.getAuthor().getId().equals(currentUser.getId());
        boolean isModerator = currentUser.getRole().equals(UserRole.Moderator);

        if (!isAuthor && !isModerator) {
            throw new ForbiddenException("Только автор или модератор может изменить статус заявки");
        }

        if (report.getStatus() != ReportStatus.Open) {
            throw new ConflictException(
                    "Разрешено изменять статус только у открытых заявок, текущий статус: " + report.getStatus()
            );
        }

        if (newStatus != ReportStatus.Closed) {
            throw new WrongStatusException(
                    "Разрешен только статус Closed, получен: " + newStatus
            );
        }

        report.setStatus(newStatus);
        return toResponse(reportRepository.save(report));
    }

    private Report findReport(UUID id ) {
        return reportRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Заявка не найдена: " + id));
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
