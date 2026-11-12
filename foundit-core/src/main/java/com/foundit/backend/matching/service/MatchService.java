package com.foundit.backend.matching.service;

import com.foundit.backend.matching.dto.MatchResponseDto;
import com.foundit.backend.matching.entity.Match;
import com.foundit.backend.matching.entity.MatchStatus;
import com.foundit.backend.matching.repository.MatchRepository;
import com.foundit.backend.matching.specification.MatchSpecifications;
import com.foundit.backend.notification.service.NotificationService;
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
            notificationService.createMatchNotification(match);
        }

        return MatchResponseDto.from(match);
    }

    private Match getMatch(UUID id) {
        return matchRepository.findWithReportsById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Match not found"));
    }
}
