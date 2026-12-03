package com.exemple.kmerquiz.services;

import com.exemple.kmerquiz.dto.UserRegisterRequest;
import com.exemple.kmerquiz.entity.User;
import com.exemple.kmerquiz.entity.UserStatus;
import com.exemple.kmerquiz.entity.enums.Role;
import com.exemple.kmerquiz.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tâche 2.4 – UserServiceTest.
 * Adaptation : pas de Generator (les id sont générés par la base) ; un doublon
 * d'e-mail lève ResponseStatusException(409) au lieu de DuplicatedRessourceException.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks UserService userService;

    private final UserRegisterRequest request =
            new UserRegisterRequest("joueur237", "joueur237@estlc.cm", "699123456", null, "Secret#2026");

    @Test
    @DisplayName("register : e-mail déjà utilisé -> 409, rien n'est enregistré")
    void register_shouldThrowConflict_whenEmailExists() {
        when(userRepository.existsByEmail("joueur237@estlc.cm")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(request))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("register : le mot de passe est encodé avant la sauvegarde")
    void register_shouldEncodePassword_beforeSaving() {
        when(userRepository.existsByEmail(any())).thenReturn(false);
        when(passwordEncoder.encode("Secret#2026")).thenReturn("$2a$hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        userService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getPassword()).isEqualTo("$2a$hash");
    }

    @Test
    @DisplayName("register : rôle PLAYER, statut ACTIVE et date d'inscription par défaut")
    void register_shouldApplyDefaultRoleAndStatus() {
        when(userRepository.existsByEmail(any())).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        userService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getRole()).isEqualTo(Role.PLAYER);
        assertThat(saved.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(saved.getInscriptionDate()).isNotNull();
    }

    @Test
    @DisplayName("findById : identifiant inconnu -> 404 (et non 500)")
    void findById_shouldThrowNotFound_whenUserIsAbsent() {
        when(userRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findById(404L))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }
}
