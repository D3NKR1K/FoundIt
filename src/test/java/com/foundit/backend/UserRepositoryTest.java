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
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;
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
class UserRepositoryTest {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private User newUser(String email) {
        return User.builder()
                .email(email)
                .passwordHash("$2a$10$hashhashhashhashhashhashhashhashhashhashhashhashhashh")
                .displayName("Test User")
                .role(UserRole.User)
                .build();
    }

    // CREATE
    @Test
    @DisplayName("Create: сохраняет пользователя и заполняет id и createdAt")
    void shouldCreateUser() {
        User saved = userRepository.saveAndFlush(newUser("anna@example.com"));

        entityManager.clear();

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getRole()).isEqualTo(UserRole.User);
    }

    @Test
    @DisplayName("Create: не позволяет сохранить два пользователя с одинаковым email")
    void shouldFailOnDuplicateEmail() {
        userRepository.saveAndFlush(newUser("duplicate@example.com"));

        entityManager.clear();

        assertThatThrownBy(() ->
                userRepository.saveAndFlush(newUser("duplicate@example.com"))
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Create: сохраняет роль Moderator как PostgreSQL enum")
    void shouldPersistModeratorRole() {
        User moderator = User.builder()
                .email("moderator@example.com")
                .passwordHash("$2a$10$hashhashhashhashhashhashhashhashhashhashhashhashhashh")
                .displayName("Test User")
                .role(UserRole.Moderator)
                .build();

        User saved = userRepository.saveAndFlush(moderator);

        entityManager.clear();

        User found = userRepository.findById(saved.getId()).orElseThrow();

        assertThat(found.getRole()).isEqualTo(UserRole.Moderator);
    }

    // READ
    @Test
    @DisplayName("Read: находит пользователя по id")
    void shouldFindById() {
        User saved = userRepository.saveAndFlush(newUser("boris@example.com"));

        entityManager.clear();

        Optional<User> found = userRepository.findById(saved.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("boris@example.com");
        assertThat(found.get().getDisplayName()).isEqualTo("Test User");
    }

    @Test
    @DisplayName("Read: возвращает пустой результат для несуществующего id")
    void shouldReturnEmptyForUnknownId() {
        Optional<User> found = userRepository.findById(UUID.randomUUID());

        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Read: находит пользователя по email")
    void shouldFindByEmail() {
        userRepository.saveAndFlush(newUser("clara@example.com"));

        entityManager.clear();

        Optional<User> found = userRepository.findByEmail("clara@example.com");

        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("clara@example.com");
    }

    @Test
    @DisplayName("Read: existsByEmail корректно определяет существование email")
    void shouldCheckExistenceByEmail() {
        userRepository.saveAndFlush(newUser("exists@example.com"));

        entityManager.clear();

        assertThat(userRepository.existsByEmail("exists@example.com")).isTrue();
        assertThat(userRepository.existsByEmail("missing@example.com")).isFalse();
    }

    @Test
    @DisplayName("Read: возвращает всех сохранённых пользователей")
    void shouldFindAllUsers() {
        userRepository.saveAndFlush(newUser("first@example.com"));
        userRepository.saveAndFlush(newUser("second@example.com"));

        entityManager.clear();

        List<User> users = userRepository.findAll();

        assertThat(users)
                .extracting(User::getEmail)
                .contains("first@example.com", "second@example.com");
    }

    // UPDATE
    @Test
    @DisplayName("Update: изменяет данные пользователя")
    void shouldUpdateUser() {
        User saved = userRepository.saveAndFlush(newUser("update@example.com"));

        entityManager.clear();

        User toUpdate = userRepository.findById(saved.getId()).orElseThrow();
        toUpdate.setDisplayName("Updated Name");
        toUpdate.setRole(UserRole.Moderator);
        userRepository.saveAndFlush(toUpdate);

        entityManager.clear();

        User updated = userRepository.findById(saved.getId()).orElseThrow();

        assertThat(updated.getDisplayName()).isEqualTo("Updated Name");
        assertThat(updated.getRole()).isEqualTo(UserRole.Moderator);
        assertThat(updated.getEmail()).isEqualTo("update@example.com");
        assertThat(updated.getCreatedAt()).isEqualTo(saved.getCreatedAt());
    }

    @Test
    @DisplayName("Update: нельзя установить email, который уже занят другим пользователем")
    void shouldFailWhenUpdatingToExistingEmail() {
        userRepository.saveAndFlush(newUser("taken@example.com"));
        User other = userRepository.saveAndFlush(newUser("other@example.com"));

        entityManager.clear();

        User toUpdate = userRepository.findById(other.getId()).orElseThrow();
        toUpdate.setEmail("taken@example.com");

        assertThatThrownBy(() -> userRepository.saveAndFlush(toUpdate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // DELETE
    @Test
    @DisplayName("Delete: удаляет пользователя по id")
    void shouldDeleteById() {
        User saved = userRepository.saveAndFlush(newUser("delete@example.com"));

        entityManager.clear();

        userRepository.deleteById(saved.getId());

        assertThat(userRepository.findById(saved.getId())).isEmpty();
        assertThat(userRepository.existsByEmail("delete@example.com")).isFalse();
    }

    @Test
    @DisplayName("Delete: удаление несуществующего id не приводит к ошибке")
    void shouldNotFailWhenDeletingUnknownId() {
        userRepository.deleteById(UUID.randomUUID());

        assertThat(userRepository.count()).isZero();
    }
}