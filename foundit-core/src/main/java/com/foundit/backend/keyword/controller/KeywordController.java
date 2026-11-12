package com.foundit.backend.keyword.controller;

import com.foundit.backend.keyword.dto.CreateKeywordDto;
import com.foundit.backend.keyword.dto.KeywordResponseDto;
import com.foundit.backend.keyword.service.KeywordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/keywords")
@RequiredArgsConstructor
@Tag(name = "Keywords", description = "Управление базой ключевых слов")
public class KeywordController {

    private final KeywordService keywordService;

    @GetMapping
    @PreAuthorize("hasAnyRole('User', 'Moderator')")
    @Operation(summary = "Получить все ключевые слова", description = "Возвращает отсортированный список всех доступных ключевых слов")
    @ApiResponse(responseCode = "200", description = "Список успешно получен")
    public List<KeywordResponseDto> getAll() {
        log.debug("REST запрос: Получение списка всех ключевых слов");
        return keywordService.findAll();
    }

    @PostMapping
    @PreAuthorize("hasRole('Moderator')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать ключевое слово", description = "Создает новое ключевое слово в базе. Доступно только модераторам.")
    @ApiResponse(responseCode = "201", description = "Ключевое слово успешно создано")
    @ApiResponse(responseCode = "409", description = "Ключевое слово уже существует")
    public KeywordResponseDto create(@Valid @RequestBody CreateKeywordDto request) {
        log.info("REST запрос: Создание нового ключевого слова: '{}'", request.name());
        return keywordService.create(request.name());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('Moderator')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить ключевое слово", description = "Удаляет ключевое слово по ID. Доступно только модераторам.")
    @ApiResponse(responseCode = "204", description = "Ключевое слово успешно удалено")
    @ApiResponse(responseCode = "409", description = "Ключевое слово используется в заявках, удаление невозможно")
    @ApiResponse(responseCode = "404", description = "Ключевое слово не найдено")
    public void delete(@PathVariable UUID id) {
        log.info("REST запрос: Удаление ключевого слова с ID: {}", id);
        keywordService.delete(id);
    }
}
