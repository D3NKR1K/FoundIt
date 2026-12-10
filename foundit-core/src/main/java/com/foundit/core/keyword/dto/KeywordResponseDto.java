package com.foundit.core.keyword.dto;

import com.foundit.core.keyword.entity.Keyword;

import java.util.UUID;

public record KeywordResponseDto(
        UUID id,
        String name
) {
    public static KeywordResponseDto from(Keyword keyword) {
        return new KeywordResponseDto(keyword.getId(), keyword.getName());
    }
}
