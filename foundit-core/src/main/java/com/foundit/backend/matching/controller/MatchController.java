package com.foundit.backend.matching.controller;

import com.foundit.backend.matching.dto.MatchResponseDto;
import com.foundit.backend.matching.dto.UpdateMatchStatusRequestDto;
import com.foundit.backend.matching.entity.MatchStatus;
import com.foundit.backend.matching.service.MatchService;
import com.foundit.backend.user.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/matches")
@RequiredArgsConstructor
@Tag(name = "Matches", description = "Совпадения: модерация и подтверждение закрытия заявок")
public class MatchController {

    private final MatchService matchService;

    @GetMapping
    @PreAuthorize("hasRole('Moderator')")
    @Operation(summary = "Получить список совпадений", description = "Возвращает список совпадений с возможностью фильтрации по статусу, минимальному score и категории.")
    @ApiResponse(responseCode = "200", description = "Список успешно получен")
    public List<MatchResponseDto> getAll(
            @RequestParam(required = false) MatchStatus status,
            @RequestParam(required = false) Integer minScore,
            @RequestParam(required = false) String category) {

        log.debug("REST запрос: Получение списка матчей с фильтрами: status={}, minScore={}, category={}", status, minScore, category);
        return matchService.findAll(status, minScore, category);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('Moderator')")
    @Operation(summary = "Получить совпадение по ID", description = "Возвращает детальную информацию о конкретном совпадении.")
    @ApiResponse(responseCode = "200", description = "Совпадение найдено")
    @ApiResponse(responseCode = "404", description = "Совпадение не найдено")
    public MatchResponseDto getById(@PathVariable UUID id) {
        log.debug("REST запрос: Получение совпадения по ID: {}", id);
        return matchService.findById(id);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('Moderator')")
    @Operation(summary = "Обновить статус совпадения", description = "Позволяет модератору подтвердить или отклонить совпадение (сменить статус с Pending на Confirmed/Rejected).")
    @ApiResponse(responseCode = "200", description = "Статус успешно обновлен")
    @ApiResponse(responseCode = "400", description = "Недопустимый статус")
    @ApiResponse(responseCode = "409", description = "Совпадение уже было рассмотрено ранее")
    public MatchResponseDto updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateMatchStatusRequestDto request,
            @AuthenticationPrincipal User moderator) {

        log.info("REST запрос: Модератор ID: {} обновляет статус совпадения ID: {} на {}", moderator.getId(), id, request.status());
        return matchService.updateStatus(id, request.status(), moderator.getId());
    }

    @PostMapping("/{id}/closure/confirm")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Подтвердить закрытие заявки", description = "Участник совпадения (автор Lost или Found заявки) подтверждает, что вещь передана. Когда подтвердили оба, обе заявки переходят в статус Closed.")
    @ApiResponse(responseCode = "200", description = "Подтверждение принято")
    @ApiResponse(responseCode = "403", description = "Пользователь не участник совпадения")
    @ApiResponse(responseCode = "404", description = "Совпадение не найдено")
    @ApiResponse(responseCode = "409", description = "Совпадение не в статусе Confirmed")
    public MatchResponseDto confirmClosure(
            @PathVariable UUID id,
            @AuthenticationPrincipal User user) {

        log.info("REST запрос: Пользователь ID: {} подтверждает закрытие по совпадению ID: {}", user.getId(), id);
        return matchService.confirmClosure(id, user);
    }
}
