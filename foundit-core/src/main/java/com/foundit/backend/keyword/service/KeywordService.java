package com.foundit.backend.keyword.service;

import com.foundit.backend.exception.NotFoundException;
import com.foundit.backend.keyword.dto.KeywordResponseDto;
import com.foundit.backend.keyword.entity.Keyword;
import com.foundit.backend.keyword.repository.KeywordRepository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class KeywordService {

    private final KeywordRepository keywordRepository;

    public List<KeywordResponseDto> findAll() {
        log.debug("Запрошен список всех ключевых слов");
        return keywordRepository.findAllByOrderByNameAsc().stream()
                .map(KeywordResponseDto::from)
                .toList();
    }

    @Transactional
    public KeywordResponseDto create(String name) {
        log.info("Попытка создать новое ключевое слово: '{}'", name);

        if (keywordRepository.existsByName(name)) {
            log.warn("Отказ в создании: ключевое слово '{}' уже существует", name);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Keyword already exists");
        }

        Keyword keyword = Keyword.builder()
                .name(name)
                .build();
        Keyword savedKeyword = keywordRepository.save(keyword);

        log.info("Ключевое слово успешно создано. ID: {}, name: '{}'", savedKeyword.getId(), savedKeyword.getName());
        return new KeywordResponseDto(savedKeyword.getId(), savedKeyword.getName());
    }

    @Transactional
    public void delete(UUID id) {
        log.info("Попытка удалить ключевое слово с ID: {}", id);

        Keyword keyword = keywordRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Отказ в удалении: ключевое слово с ID: {} не найдено", id);
                    return new ResponseStatusException(HttpStatus.NOT_FOUND, "Keyword not found");
                });

        if (keywordRepository.isUsed(id)) {
            log.warn("Отказ в удалении: ключевое слово с ID: {} ('{}') используется в отчетах", id, keyword.getName());
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Keyword is used in reports");
        }

        keywordRepository.delete(keyword);
        log.info("Ключевое слово с ID: {} ('{}') успешно удалено", id, keyword.getName());
    }

    @Transactional
    public Set<Keyword> resolveKeywords(Collection<String> names) {
        if (names == null || names.isEmpty()) {
            log.debug("Передан пустой список ключевых слов для разрешения");
            return Set.of();
        }

        log.debug("Разрешение {} ключевых слов", names.size());

        Set<Keyword> resolved = names.stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(String::toLowerCase)
                .distinct()
                .map(name -> keywordRepository.findByName(name)
                        .orElseThrow(() -> {
                            log.warn("Ключевое слово '{}' не найдено при разрешении", name);
                            return new NotFoundException("Ключевое слово " + name + " не найдено");
                        }))
                .collect(Collectors.toSet());

        log.debug("Успешно разрешено {} ключевых слов", resolved.size());
        return resolved;
    }
}