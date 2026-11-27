package com.foundit.backend.matching.service;

import com.foundit.backend.exception.ConflictException;
import com.foundit.backend.exception.ForbiddenException;
import com.foundit.backend.exception.NotFoundException;
import com.foundit.backend.matching.dto.MatchResponseDto;
import com.foundit.backend.matching.entity.Match;
import com.foundit.backend.matching.entity.MatchStatus;
import com.foundit.backend.matching.repository.MatchRepository;
import com.foundit.backend.matching.specification.MatchSpecifications;
import com.foundit.backend.notification.service.NotificationService;
import com.foundit.backend.report.entity.Report;
import com.foundit.backend.report.entity.ReportStatus;
import com.foundit.backend.user.entity.User;
import com.foundit.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MatchService {

    private final MatchRepository matchRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public List<MatchResponseDto> findAll(
            MatchStatus status, Integer minScore, String category) {
        Sort sort = Sort.by(Sort.Direction.DESC, "score")
                .and(Sort.by(Sort.Direction.DESC, "createdAt"));

        return matchRepository
                .findAll(MatchSpecifications.withFilters(status, minScore, category), sort)
                .stream()
                .map(MatchResponseDto::from)
                .toList();
    }

    public MatchResponseDto findById(UUID id) {
        return MatchResponseDto.from(getMatch(id));
    }

    @Transactional
    public MatchResponseDto updateStatus(UUID id, MatchStatus newStatus, UUID moderatorId) {
        if (newStatus == MatchStatus.Pending) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Status must be Confirmed or Rejected");
        }

        Match match = getMatch(id);
        if (match.getStatus() != MatchStatus.Pending) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Match has already been reviewed");
        }

        match.setStatus(newStatus);
        match.setReviewedBy(userRepository.getReferenceById(moderatorId));
        match.setReviewedAt(OffsetDateTime.now());

        if (newStatus == MatchStatus.Confirmed) {
            Report lost = match.getLostReport();
            Report found = match.getFoundReport();
            if (lost.getStatus() != ReportStatus.Open || found.getStatus() != ReportStatus.Open) {
                throw new ConflictException("Одна из заявок уже не открыта");
            }
            lost.setStatus(ReportStatus.Matched);
            found.setStatus(ReportStatus.Matched);
            notificationService.createMatchNotification(match);
        }

        return MatchResponseDto.from(match);
    }

    @Transactional
    public MatchResponseDto confirmClosure(UUID matchId, User user) {
        Match match = matchRepository.findForUpdateById(matchId)
                .orElseThrow(() -> new NotFoundException("Совпадение не найдено"));

        if (match.getStatus() != MatchStatus.Confirmed) {
            throw new ConflictException("Закрытие доступно только для подтверждённых совпадений");
        }

        if (match.getLostReport().getStatus() != ReportStatus.Matched || match.getFoundReport().getStatus() != ReportStatus.Matched) {
            throw new ConflictException("Закрытие доступно только для заявок со статусом Matched");
        }

        Report lost = match.getLostReport();
        Report found = match.getFoundReport();
        boolean isLostAuthor = lost.getAuthor().getId().equals(user.getId());
        boolean isFoundAuthor = found.getAuthor().getId().equals(user.getId());
        if (!isLostAuthor && !isFoundAuthor) {
            throw new ForbiddenException("Вы не участник этого совпадения");
        }

        if ((isLostAuthor && match.getLostConfirmedAt() != null) || (isFoundAuthor && match.getFoundConfirmedAt() != null)) {
            throw new ConflictException("Данная заявка уже закрыта с вашей стороны");
        }

        OffsetDateTime now = OffsetDateTime.now();
        if (isLostAuthor && match.getLostConfirmedAt() == null) match.setLostConfirmedAt(now);
        if (isFoundAuthor && match.getFoundConfirmedAt() == null) match.setFoundConfirmedAt(now);

        boolean both = match.getLostConfirmedAt() != null && match.getFoundConfirmedAt() != null;
        if (both) {
            lost.setStatus(ReportStatus.Closed);
            found.setStatus(ReportStatus.Closed);
            matchRepository.findCompetingMatches(MatchStatus.Pending, match.getId(),
                            List.of(lost.getId(), found.getId()))
                    .forEach(m -> m.setStatus(MatchStatus.Rejected));
            notificationService.createClosureCompletedNotification(match);
        } else {
            User other = isLostAuthor ? found.getAuthor() : lost.getAuthor();
            if (!other.getId().equals(user.getId())) {
                notificationService.createClosureRequestedNotification(match, other, user);
            }
        }
        return MatchResponseDto.from(match);
    }

    private Match getMatch(UUID id) {
        return matchRepository.findWithReportsById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Match not found"));
    }
}
