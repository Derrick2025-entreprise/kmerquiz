package com.exemple.kmerquiz.repository;

import com.exemple.kmerquiz.entity.User;
import com.exemple.kmerquiz.entity.UserStatus;
import com.exemple.kmerquiz.entity.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tâche 5.1 – UserRepositoryTest.
 * Méthodes réelles du projet : existsByEmail et findByEmail (pas de recherche par pseudo
 * ni de requête "sans avatar").
 */
@DataJpaTest
@ActiveProfiles("test")
class UserRepositoryTest {

    @Autowired UserRepository userRepository;

    private User user(String pseudo, String email, String avatar) {
        User u = new User();
        u.setPseudo(pseudo);
        u.setEmail(email);
        u.setPhone("699123456");
        u.setPassword("hash");
        u.setInscriptionDate(LocalDate.now());
        u.setRole(Role.PLAYER);
        u.setStatus(UserStatus.ACTIVE);
        u.setAvatar(avatar);
        return u;
    }

    @BeforeEach
    void setUp() {
        userRepository.saveAll(List.of(
                user("ngonoAlice", "alice@estlc.cm", null),
                user("essombaBob", "bob@gmail.com", "bob.png")));
    }

    @Test
    @DisplayName("existsByEmail détecte un e-mail existant")
    void existsByEmail_shouldDetectExistingEmail() {
        assertThat(userRepository.existsByEmail("alice@estlc.cm")).isTrue();
        assertThat(userRepository.existsByEmail("inconnu@estlc.cm")).isFalse();
    }

    @Test
    @DisplayName("findByEmail renvoie le bon utilisateur, et vide si l'e-mail est inconnu")
    void findByEmail_shouldReturnMatchingUser() {
        assertThat(userRepository.findByEmail("bob@gmail.com"))
                .get()
                .extracting(User::getPseudo)
                .isEqualTo("essombaBob");
        assertThat(userRepository.findByEmail("BOB@gmail.com")).isEmpty(); // sensible à la casse
    }

    @Test
    @DisplayName("L'e-mail est unique : un doublon est refusé par la base")
    void email_shouldBeUnique() {
        assertThatThrownBy(() -> userRepository.saveAndFlush(user("autreAlice", "alice@estlc.cm", null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
