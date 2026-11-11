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

import static org.assertj.core.api.Assertions.assertThat;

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

    @Test
    @DisplayName("CREATE")
    void shouldCreateKeyword() {
        Keyword savedKeyword = keywordRepository.saveAndFlush(newKeyword("футляр"));

        assertThat(savedKeyword.getId()).isNotNull();
    }

    @Test
    @DisplayName("READ")
    void shouldFindById() {
        Keyword savedKeyword = keywordRepository.saveAndFlush(newKeyword("чёрный"));

        entityManager.clear();
        Keyword fetchedKeyword = keywordRepository.findById(savedKeyword.getId()).orElseThrow();

        assertThat(fetchedKeyword)
                .usingRecursiveComparison()
                .isEqualTo(savedKeyword);
    }

    @Test
    @DisplayName("UPDATE")
    void shouldUpdateKeyword() {
        Keyword savedKeyword = keywordRepository.saveAndFlush(newKeyword("чёрный"));

        entityManager.clear();
        Keyword fetchedKeyword = keywordRepository.findById(savedKeyword.getId()).orElseThrow();

        fetchedKeyword.setName("белый");
        entityManager.flush();

        entityManager.clear();
        Keyword updatedKeyword = keywordRepository.findById(savedKeyword.getId()).orElseThrow();

        assertThat(updatedKeyword)
                .usingRecursiveComparison()
                .ignoringFields("name")
                .isEqualTo(fetchedKeyword);
        assertThat(updatedKeyword.getName()).isEqualTo("белый");
    }

    @Test
    @DisplayName("DELETE")
    void shouldDeleteById() {
        Keyword savedKeyword = keywordRepository.saveAndFlush(newKeyword("красный"));

        keywordRepository.deleteById(savedKeyword.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(keywordRepository.findById(savedKeyword.getId())).isEmpty();
    }
}