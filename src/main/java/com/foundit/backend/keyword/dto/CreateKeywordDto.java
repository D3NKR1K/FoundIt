package com.foundit.backend.keyword.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateKeywordDto(
        @NotBlank
        @Size(max = 50)
        String name
) {
    public CreateKeywordDto {
        if (name != null) {
            name = name.trim().replaceAll("\\s+", " ").toLowerCase();
        }
    }
}
