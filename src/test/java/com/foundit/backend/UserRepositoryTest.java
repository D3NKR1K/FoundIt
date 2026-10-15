package com.foundit.backend;

import com.foundit.backend.user.entity.User;
import com.foundit.backend.user.entity.UserRole;
import com.foundit.backend.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.util.UUID;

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
class UserRepositoryTest {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private User newUser() {
        return User.builder()
                .email("test@test.com")
                .passwordHash("0".repeat(100))
                .displayName("Test User")
                .role(UserRole.User)
                .build();
    }

    @Test
    @DisplayName("CREATE")
    void shouldCreateUser() {
        User savedUser = userRepository.saveAndFlush(newUser());

        assertThat(savedUser.getId()).isNotNull();
        assertThat(savedUser.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("READ")
    void shouldFindById() {
        User savedUser = userRepository.saveAndFlush(newUser());
        UUID savedId = savedUser.getId();

        entityManager.clear();
        User fetchedUser = userRepository.findById(savedId).orElseThrow();

        assertThat(fetchedUser)
                .usingRecursiveComparison()
                .ignoringFields("createdAt")
                .isEqualTo(savedUser);
        assertThat(fetchedUser.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("UPDATE")
    void shouldUpdateUser() {
        User savedUser = userRepository.saveAndFlush(newUser());

        entityManager.clear();
        User fetchedUser = userRepository.findById(savedUser.getId()).orElseThrow();

        fetchedUser.setRole(UserRole.Moderator);
        entityManager.flush();

        entityManager.clear();
        User updatedUser = userRepository.findById(fetchedUser.getId()).orElseThrow();

        assertThat(updatedUser)
                .usingRecursiveComparison()
                .ignoringFields("createdAt", "role")
                .isEqualTo(fetchedUser);
        assertThat(updatedUser.getCreatedAt()).isNotNull();
        assertThat(updatedUser.getRole()).isEqualTo(UserRole.Moderator);
    }

    @Test
    @DisplayName("DELETE")
    void shouldDeleteById() {
        User savedUser = userRepository.saveAndFlush(newUser());

        userRepository.deleteById(savedUser.getId());
        entityManager.flush();

        entityManager.clear();
        assertThat(userRepository.findById(savedUser.getId())).isEmpty();
    }
}