package com.foundit.core.report.dto;

import com.foundit.core.report.entity.ReportStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequestDto(@NotNull ReportStatus status) {}
