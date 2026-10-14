package com.foundit.backend;

import com.foundit.backend.keyword.entity.Keyword;
import com.foundit.backend.keyword.repository.KeywordRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = {
        "spring.docker.compose.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true"
})
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import(TestcontainersConfiguration.class)
class KeywordRepositoryTest {

    @Autowired
    private KeywordRepository keywordRepository;

    @Autowired
    private EntityManager entityManager;

    private Keyword newKeyword(String name) {
        return Keyword.builder()
                .name(name)
                .build();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    // CREATE
    @Test
    @DisplayName("Create: сохраняет ключевое слово и генерирует id")
    void shouldCreateKeyword() {
        Keyword saved = keywordRepository.saveAndFlush(
                newKeyword("футляр")
        );

        UUID keywordId = saved.getId();

        assertThat(keywordId).isNotNull();

        entityManager.clear();

        Keyword found = keywordRepository.findById(keywordId)
                .orElseThrow();

        assertThat(found.getName()).isEqualTo("футляр");
    }

    @Test
    @DisplayName("Create: запрещает повторяющееся название")
    void shouldRejectDuplicateName() {
        keywordRepository.saveAndFlush(newKeyword("очки"));
        entityManager.clear();

        assertThatThrownBy(() ->
                keywordRepository.saveAndFlush(newKeyword("очки"))
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Create: запрещает null в названии")
    void shouldRejectNullName() {
        assertThatThrownBy(() ->
                keywordRepository.saveAndFlush(newKeyword(null))
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    // READ
    @Test
    @DisplayName("Read: находит ключевое слово по id")
    void shouldFindById() {
        Keyword saved = keywordRepository.saveAndFlush(
                newKeyword("черный")
        );

        UUID keywordId = saved.getId();

        entityManager.clear();

        Keyword found = keywordRepository.findById(keywordId)
                .orElseThrow();

        assertThat(found.getId()).isEqualTo(keywordId);
        assertThat(found.getName()).isEqualTo("черный");
    }

    @Test
    @DisplayName("Read: неизвестный id возвращает пустой результат")
    void shouldReturnEmptyForUnknownId() {
        assertThat(keywordRepository.findById(UUID.randomUUID()))
                .isEmpty();
    }

    @Test
    @DisplayName("Read: возвращает сохранённые ключевые слова")
    void shouldFindAllKeywords() {
        Keyword first = keywordRepository.saveAndFlush(
                newKeyword("футляр")
        );

        Keyword second = keywordRepository.saveAndFlush(
                newKeyword("очки")
        );

        UUID firstId = first.getId();
        UUID secondId = second.getId();

        entityManager.clear();

        assertThat(keywordRepository.findAll())
                .extracting(Keyword::getId)
                .contains(firstId, secondId);
    }

    // UPDATE
    @Test
    @DisplayName("Update: изменяет название ключевого слова")
    void shouldUpdateKeyword() {
        Keyword saved = keywordRepository.saveAndFlush(
                newKeyword("черный")
        );

        UUID keywordId = saved.getId();

        entityManager.clear();

        Keyword keyword = keywordRepository.findById(keywordId)
                .orElseThrow();

        keyword.setName("чёрный");

        keywordRepository.saveAndFlush(keyword);
        entityManager.clear();

        Keyword updated = keywordRepository.findById(keywordId)
                .orElseThrow();

        assertThat(updated.getId()).isEqualTo(keywordId);
        assertThat(updated.getName()).isEqualTo("чёрный");
    }

    @Test
    @DisplayName("Update: запрещает изменение названия на уже существующее")
    void shouldRejectUpdateToExistingName() {
        keywordRepository.saveAndFlush(newKeyword("очки"));

        Keyword other = keywordRepository.saveAndFlush(
                newKeyword("футляр")
        );

        UUID otherId = other.getId();

        entityManager.clear();

        Keyword keyword = keywordRepository.findById(otherId)
                .orElseThrow();

        keyword.setName("очки");

        assertThatThrownBy(() ->
                keywordRepository.saveAndFlush(keyword)
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    // DELETE
    @Test
    @DisplayName("Delete: удаляет неиспользуемое ключевое слово")
    void shouldDeleteKeyword() {
        Keyword saved = keywordRepository.saveAndFlush(
                newKeyword("красный")
        );

        UUID keywordId = saved.getId();

        entityManager.clear();

        keywordRepository.deleteById(keywordId);
        flushAndClear();

        assertThat(keywordRepository.findById(keywordId)).isEmpty();
    }

    @Test
    @DisplayName("Delete: неизвестный id не изменяет количество ключевых слов")
    void shouldIgnoreUnknownIdOnDelete() {
        long countBefore = keywordRepository.count();

        keywordRepository.deleteById(UUID.randomUUID());
        flushAndClear();

        assertThat(keywordRepository.count()).isEqualTo(countBefore);
    }
}