package com.foundit.backend.matching.dto;

import com.foundit.backend.matching.entity.Match;
import com.foundit.backend.matching.entity.MatchStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record MatchResponseDto(
        UUID id,
        Integer score,
        MatchStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime reviewedAt,
        UUID reviewedById,
        OffsetDateTime lostConfirmedAt,
        OffsetDateTime foundConfirmedAt,
        ReportBriefDto lostReport,
        ReportBriefDto foundReport
) {
    public static MatchResponseDto from(Match match) {
        return new MatchResponseDto(
                match.getId(),
                match.getScore(),
                match.getStatus(),
                match.getCreatedAt(),
                match.getReviewedAt(),
                match.getReviewedBy() == null ? null : match.getReviewedBy().getId(),
                match.getLostConfirmedAt(),
                match.getFoundConfirmedAt(),
                ReportBriefDto.from(match.getLostReport()),
                ReportBriefDto.from(match.getFoundReport())
        );
    }
}