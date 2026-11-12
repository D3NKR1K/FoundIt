package com.foundit.backend.notification.controller;

import com.foundit.backend.common.dto.PageResponseDto;
import com.foundit.backend.notification.dto.NotificationResponseDto;
import com.foundit.backend.notification.dto.ReadAllResponseDto;
import com.foundit.backend.notification.dto.UnreadCountResponseDto;
import com.foundit.backend.notification.service.NotificationService;
import com.foundit.backend.user.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Управление уведомлениями пользователя")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "Получить мои уведомления", description = "Возвращает пагинированный список уведомлений текущего пользователя с возможностью фильтрации по статусу прочтения.")
    @ApiResponse(responseCode = "200", description = "Список уведомлений получен")
    public PageResponseDto<NotificationResponseDto> myNotifications(
            @AuthenticationPrincipal User currentUser,
            @RequestParam(required = false) Boolean isRead,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        log.debug("REST запрос: Получение уведомлений для User ID: {}, filter isRead: {}, page: {}, size: {}", currentUser.getId(), isRead, pageable.getPageNumber(), pageable.getPageSize());

        return notificationService.getMyNotifications(currentUser, isRead, pageable);
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Получить количество непрочитанных", description = "Возвращает количество непрочитанных уведомлений. Часто используется фронтендом для отображения бейджика.")
    @ApiResponse(responseCode = "200", description = "Количество получено")
    public UnreadCountResponseDto unreadCount(
            @AuthenticationPrincipal User currentUser
    ) {
        log.debug("REST запрос: Получение счетчика непрочитанных уведомлений для User ID: {}", currentUser.getId());

        return notificationService.getUnreadCount(currentUser);
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Отметить уведомление как прочитанное", description = "Меняет статус конкретного уведомления на 'прочитано'.")
    @ApiResponse(responseCode = "200", description = "Уведомление успешно прочитано")
    @ApiResponse(responseCode = "404", description = "Уведомление не найдено или не принадлежит пользователю")
    public NotificationResponseDto markAsRead(
            @AuthenticationPrincipal User currentUser,
            @PathVariable UUID id
    ) {
        log.info("REST запрос: Пользователь ID: {} отмечает уведомление ID: {} как прочитанное", currentUser.getId(), id);

        return notificationService.markAsRead(currentUser, id);
    }

    @PatchMapping("/read-all")
    @Operation(summary = "Отметить все как прочитанные", description = "Помечает все уведомления текущего пользователя как прочитанные.")
    @ApiResponse(responseCode = "200", description = "Все уведомления успешно прочитаны")
    public ReadAllResponseDto markAllAsRead(
            @AuthenticationPrincipal User currentUser
    ) {
        log.info("REST запрос: Пользователь ID: {} отмечает ВСЕ уведомления как прочитанные", currentUser.getId());

        ReadAllResponseDto response = notificationService.markAllAsRead(currentUser);

        log.info("Пользователь ID: {} прочитал {} уведомлений", currentUser.getId(), response.updated());

        return response;
    }
}