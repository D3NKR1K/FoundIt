package com.foundit.backend.matching.dto;

import com.foundit.backend.matching.entity.MatchStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateMatchStatusRequestDto(
        @NotNull
        MatchStatus status
) {
}
