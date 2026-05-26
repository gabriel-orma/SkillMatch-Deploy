package com.example.skillmatchproject.repositories;

import com.example.skillmatchproject.entities.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@DisplayName("UserRepository Integration Tests")
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TestEntityManager em;

    private User createValidUser(String email) {
        return User.builder()
                .firstName("John")
                .lastName("Doe")
                .email(email)
                .password("securePassword123")
                .build();
    }

    @Test
    @DisplayName("Should find user by email when user exists")
    void shouldFindUserByEmailWhenUserExists() {
        User user = createValidUser("test@user.com");
        em.persistAndFlush(user);

        Optional<User> found = userRepository.findByEmail("test@user.com");

        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("test@user.com");
    }

    @Test
    @DisplayName("Should return empty when email is not found")
    void shouldReturnEmptyWhenEmailIsNotFound() {
        Optional<User> found = userRepository.findByEmail("nonexistent@user.com");

        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should return true when email exists")
    void shouldReturnTrueWhenEmailExists() {
        User user = createValidUser("exist@user.com");
        em.persistAndFlush(user);

        boolean exists = userRepository.existsByEmail("exist@user.com");

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Should return false when email does not exist")
    void shouldReturnFalseWhenEmailDoesNotExist() {
        boolean exists = userRepository.existsByEmail("doesnotexist@user.com");

        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Should save and retrieve user with all fields")
    void shouldSaveAndRetrieveUserWithAllFields() {
        User user = User.builder()
                .firstName("Maria")
                .lastName("Garcia")
                .email("maria@user.com")
                .password("hashed")
                .githubUser("mariagh")
                .build();

        User saved = userRepository.save(user);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getGithubUser()).isEqualTo("mariagh");
    }
}
