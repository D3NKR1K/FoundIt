package com.foundit.backend.report.controller;

import com.foundit.backend.common.dto.PageResponseDto;
import com.foundit.backend.report.dto.CreateReportRequestDto;
import com.foundit.backend.report.dto.ReportResponseDto;
import com.foundit.backend.report.dto.UpdateReportRequestDto;
import com.foundit.backend.report.dto.UpdateStatusRequestDto;
import com.foundit.backend.report.service.ReportService;
import com.foundit.backend.user.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@Tag(name = "Reports", description = "Управление заявками о потерях и находках")
public class ReportController {

    private final ReportService reportService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать заявку", description = "Создает новую заявку (потеря/находка) и запускает фоновый процесс поиска совпадений (матчинга).")
    @ApiResponse(responseCode = "201", description = "Заявка успешно создана")
    @ApiResponse(responseCode = "400", description = "Некорректные данные запроса")
    public ReportResponseDto create(
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody CreateReportRequestDto request) {

        log.info("REST запрос: Создание заявки пользователем ID: {}, Kind: {}, Title: '{}'", currentUser.getId(), request.kind(), request.title());

        return reportService.create(currentUser, request);
    }

    @GetMapping("/my")
    @Operation(summary = "Получить мои заявки", description = "Возвращает пагинированный список заявок текущего пользователя.")
    @ApiResponse(responseCode = "200", description = "Список заявок получен")
    public PageResponseDto<ReportResponseDto> myReports(
            @AuthenticationPrincipal User currentUser,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        log.debug("REST запрос: Получение списка заявок для User ID: {}, page: {}, size: {}", currentUser.getId(), pageable.getPageNumber(), pageable.getPageSize());

        return reportService.getMyReports(currentUser, pageable);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Обновить заявку", description = "Позволяет автору отредактировать открытую заявку.")
    @ApiResponse(responseCode = "200", description = "Заявка успешно обновлена")
    @ApiResponse(responseCode = "403", description = "Пользователь не является автором заявки")
    @ApiResponse(responseCode = "404", description = "Заявка не найдена")
    @ApiResponse(responseCode = "409", description = "Заявка не находится в статусе Open")
    public ReportResponseDto update(
            @AuthenticationPrincipal User currentUser,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateReportRequestDto request
    ) {
        log.info("REST запрос: Обновление заявки ID: {} пользователем ID: {}", id, currentUser.getId());
        return reportService.update(currentUser, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить заявку", description = "Позволяет автору или модератору удалить заявку, если на нее нет ссылок из матчей.")
    @ApiResponse(responseCode = "204", description = "Заявка успешно удалена")
    @ApiResponse(responseCode = "403", description = "Недостаточно прав")
    @ApiResponse(responseCode = "404", description = "Заявка не найдена")
    @ApiResponse(responseCode = "409", description = "На заявку ссылаются матчи, удаление невозможно")
    public void delete(
            @AuthenticationPrincipal User currentUser,
            @PathVariable UUID id) {

        log.info("REST запрос: Удаление заявки ID: {} пользователем ID: {}", id, currentUser.getId());
        reportService.delete(currentUser, id);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Изменить статус заявки", description = "Позволяет автору или модератору закрыть заявку.")
    @ApiResponse(responseCode = "200", description = "Статус успешно обновлен")
    @ApiResponse(responseCode = "403", description = "Недостаточно прав")
    @ApiResponse(responseCode = "409", description = "Недопустимый переход статуса")
    public ReportResponseDto updateStatus(
            @AuthenticationPrincipal User currentUser,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateStatusRequestDto request) {

        log.info("REST запрос: Смена статуса заявки ID: {} на {} пользователем ID: {}", id, request.status(), currentUser.getId());

        return reportService.updateStatus(currentUser, id, request.status());
    }
}