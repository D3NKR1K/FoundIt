package com.foundit.backend.keyword.controller;

import com.foundit.backend.keyword.dto.CreateKeywordDto;
import com.foundit.backend.keyword.dto.KeywordResponseDto;
import com.foundit.backend.keyword.service.KeywordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/keywords")
@RequiredArgsConstructor
public class KeywordController {

    private final KeywordService keywordService;

    @GetMapping
    @PreAuthorize("hasAnyRole('User', 'Moderator')")
    public List<KeywordResponseDto> getAll() {
        return keywordService.findAll();
    }

    @PostMapping
    @PreAuthorize("hasRole('Moderator')")
    public ResponseEntity<KeywordResponseDto> create(
            @Valid @RequestBody CreateKeywordDto request
    ) {
        KeywordResponseDto keyword = keywordService.create(request.name());
        return ResponseEntity.status(HttpStatus.CREATED).body(keyword);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('Moderator')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        keywordService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
