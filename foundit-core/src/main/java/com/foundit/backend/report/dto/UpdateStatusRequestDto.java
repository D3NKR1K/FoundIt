package com.foundit.backend.report.dto;

import com.foundit.backend.report.entity.ReportStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequestDto(@NotNull ReportStatus status) {}
