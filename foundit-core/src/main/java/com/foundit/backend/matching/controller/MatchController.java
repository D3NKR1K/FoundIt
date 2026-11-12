package com.foundit.backend.matching.controller;

import com.foundit.backend.matching.dto.MatchResponseDto;
import com.foundit.backend.matching.dto.UpdateMatchStatusRequestDto;
import com.foundit.backend.matching.entity.MatchStatus;
import com.foundit.backend.matching.service.MatchService;
import com.foundit.backend.user.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/matches")
@RequiredArgsConstructor
@PreAuthorize("hasRole('Moderator')")
public class MatchController {

    private final MatchService matchService;

    @GetMapping
    public List<MatchResponseDto> getAll(
            @RequestParam(required = false) MatchStatus status,
            @RequestParam(required = false) Integer minScore,
            @RequestParam(required = false) String category) {
        return matchService.findAll(status, minScore, category);
    }

    @GetMapping("/{id}")
    public MatchResponseDto getById(@PathVariable UUID id) {
        return matchService.findById(id);
    }

    @PatchMapping("/{id}/status")
    public MatchResponseDto updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateMatchStatusRequestDto request,
            @AuthenticationPrincipal User moderator) {
        return matchService.updateStatus(id, request.status(), moderator.getId());
    }
}
