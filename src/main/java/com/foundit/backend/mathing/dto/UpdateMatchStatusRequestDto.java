package com.foundit.backend.mathing.dto;

import com.foundit.backend.mathing.entity.MatchStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateMatchStatusRequestDto(
        @NotNull
        MatchStatus status
) {
}
