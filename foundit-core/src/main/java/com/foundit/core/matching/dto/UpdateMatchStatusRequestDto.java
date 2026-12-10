package com.foundit.core.matching.dto;

import com.foundit.core.matching.entity.MatchStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateMatchStatusRequestDto(
        @NotNull
        MatchStatus status
) {
}
