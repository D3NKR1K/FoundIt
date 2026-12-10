package com.foundit.core.auth.dto;

public record AuthResponseDto(
        String accessToken,
        String refreshToken,
        long expiresIn
) {}
