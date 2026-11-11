package com.foundit.backend.matching.dto;

import com.foundit.backend.report.entity.Report;
import com.foundit.backend.report.entity.ReportKind;
import com.foundit.backend.report.entity.ReportStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ReportBriefDto(
        UUID id,
        ReportKind kind,
        String title,
        String description,
        String category,
        String city,
        String location,
        OffsetDateTime occurredAt,
        ReportStatus status
) {
    public static ReportBriefDto from(Report report) {
        return new ReportBriefDto(
                report.getId(),
                report.getKind(),
                report.getTitle(),
                report.getDescription(),
                report.getCategory(),
                report.getCity(),
                report.getLocation(),
                report.getOccurredAt(),
                report.getStatus()
        );
    }
}
