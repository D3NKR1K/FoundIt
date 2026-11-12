package com.foundit.backend.auth.controller;

import com.foundit.backend.auth.dto.AuthResponseDto;
import com.foundit.backend.auth.dto.LoginRequestDto;
import com.foundit.backend.auth.dto.RefreshRequestDto;
import com.foundit.backend.auth.dto.RegisterRequestDto;
import com.foundit.backend.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Управление аутентификацией и токенами доступа")
public class AuthController {
    private final AuthService authService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Регистрация", description = "Создает нового пользователя и возвращает пару токенов")
    @ApiResponse(responseCode = "201", description = "Пользователь успешно зарегистрирован")
    @ApiResponse(responseCode = "409", description = "Email уже занят")
    public AuthResponseDto register(@Valid @RequestBody RegisterRequestDto request) {
        log.info("REST запрос: Регистрация нового пользователя с email: {}", request.email());
        return authService.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Вход", description = "Аутентифицирует пользователя и возвращает пару токенов")
    @ApiResponse(responseCode = "200", description = "Успешный вход")
    @ApiResponse(responseCode = "401", description = "Неверный email или пароль")
    public AuthResponseDto login(@Valid @RequestBody LoginRequestDto request) {
        log.info("REST запрос: Вход для email: {}", request.email());
        return authService.login(request);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Обновление токена", description = "Принимает refresh токен и выдает новый access токен")
    @ApiResponse(responseCode = "200", description = "Токен успешно обновлен")
    @ApiResponse(responseCode = "401", description = "Неверный или истекший refresh токен")
    public AuthResponseDto refresh(@Valid @RequestBody RefreshRequestDto request) {
        log.info("REST запрос: Обновление access токена");
        return authService.refresh(request);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Выход", description = "Инвалидирует (удаляет) переданный refresh токен")
    @ApiResponse(responseCode = "204", description = "Успешный выход (тело ответа отсутствует)")
    public void logout(@Valid @RequestBody RefreshRequestDto request) {
        log.info("REST запрос: Выход из системы");
        authService.logout(request);
    }
}
