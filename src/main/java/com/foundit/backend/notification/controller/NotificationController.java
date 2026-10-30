package com.foundit.backend.notification.controller;

import com.foundit.backend.common.dto.PageResponseDto;
import com.foundit.backend.notification.dto.NotificationResponseDto;
import com.foundit.backend.notification.dto.ReadAllResponseDto;
import com.foundit.backend.notification.dto.UnreadCountResponseDto;
import com.foundit.backend.notification.service.NotificationService;
import com.foundit.backend.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public PageResponseDto<NotificationResponseDto> myNotifications(
            @AuthenticationPrincipal User currentUser,
            @RequestParam(required = false) Boolean isRead,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
            ) {
        return notificationService.getMyNotifications(currentUser, isRead, pageable);
    }

    @GetMapping("/unread-count")
    public UnreadCountResponseDto unreadCount(
            @AuthenticationPrincipal User currentUser
    ) {
        return notificationService.getUnreadCount(currentUser);
    }

    @PatchMapping("/{id}/read")
    public NotificationResponseDto markAsRead(
            @AuthenticationPrincipal User currentUser,
            @PathVariable UUID id
            ) {
        return notificationService.markAsRead(currentUser, id);
    }

    @PatchMapping("/read-all")
    public ReadAllResponseDto markAllAsRead(
            @AuthenticationPrincipal User currentUser
    ) {
        return notificationService.markAllAsRead(currentUser);
    }
}
