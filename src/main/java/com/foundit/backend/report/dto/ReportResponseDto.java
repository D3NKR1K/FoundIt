package com.foundit.backend.report.dto;

import com.foundit.backend.report.entity.ReportKind;
import com.foundit.backend.report.entity.ReportStatus;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record ReportResponseDto(
        UUID id,
        ReportKind kind,
        String title,
        String description,
        String category,
        String city,
        String location,
        OffsetDateTime occurredAt,
        ReportStatus status,
        OffsetDateTime createdAt,
        AuthorDto author,
        List<String> keywords
) {}
