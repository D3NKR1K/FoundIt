package com.foundit.backend.auth.dto;

public record AuthResponseDto(
        String accessToken,
        String refreshToken,
        long expiresIn
) {}
