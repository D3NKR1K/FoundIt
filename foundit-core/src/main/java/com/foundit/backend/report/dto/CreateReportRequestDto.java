package com.foundit.backend.report.dto;

import com.foundit.backend.report.entity.ReportKind;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.List;

public record CreateReportRequestDto(
        @NotNull ReportKind kind,
        @NotBlank @Size(max = 50) String title,
        @NotBlank String description,
        @NotBlank @Size(max = 50) String category,
        @NotBlank @Size(max = 120) String city,
        @NotBlank @Size(max = 255) String location,
        @NotNull @PastOrPresent OffsetDateTime occurredAt,
        List<@Size(max = 20) String> keywords
) {}
