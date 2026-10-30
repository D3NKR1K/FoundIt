package com.foundit.backend.report.controller;

import com.foundit.backend.common.dto.PageResponseDto;
import com.foundit.backend.report.dto.CreateReportRequestDto;
import com.foundit.backend.report.dto.ReportResponseDto;
import com.foundit.backend.report.dto.UpdateReportRequestDto;
import com.foundit.backend.report.dto.UpdateStatusRequestDto;
import com.foundit.backend.report.service.ReportService;
import com.foundit.backend.user.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReportResponseDto create(
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody CreateReportRequestDto request) {
        return reportService.create(currentUser, request);
    }

    @GetMapping("/my")
    public PageResponseDto<ReportResponseDto> myReports(
            @AuthenticationPrincipal User currentUser,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
            ) {
        return reportService.getMyReports(currentUser, pageable);
    }

    @PatchMapping("/{id}")
    public ReportResponseDto update(
            @AuthenticationPrincipal User currentUser,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateReportRequestDto request
            ) {
        return reportService.update(currentUser, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal User currentUser,
            @PathVariable UUID id) {
        reportService.delete(currentUser, id);
    }

    @PatchMapping("/{id}/status")
    public ReportResponseDto updateStatus(
            @AuthenticationPrincipal User currentUser,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateStatusRequestDto request) {
        return reportService.updateStatus(currentUser, id, request.status());
    }
}
