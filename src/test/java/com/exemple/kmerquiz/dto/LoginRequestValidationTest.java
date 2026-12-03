package com.exemple.kmerquiz.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Tâche 4.2 – équivalent de LoginRequestDTO : LoginRequest. */
class LoginRequestValidationTest {
    private static Validator validator;

    @BeforeAll
    static void init() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of("e-mail vide", new LoginRequest("", "secret"), "email"),
                Arguments.of("e-mail mal formé", new LoginRequest("joueur237", "secret"), "email"),
                Arguments.of("mot de passe vide", new LoginRequest("joueur@estlc.cm", " "), "password"),
                Arguments.of("mot de passe absent", new LoginRequest("joueur@estlc.cm", null), "password")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRequests")
    void shouldReportViolationOnExpectedField(String cas, LoginRequest dto, String champ) {
        assertThat(validator.validate(dto))
                .extracting(v -> v.getPropertyPath().toString())
                .containsExactly(champ);
    }

    @Test
    @DisplayName("Une connexion valide ne produit aucune violation")
    void validRequest_shouldHaveNoViolation() {
        assertThat(validator.validate(new LoginRequest("joueur@estlc.cm", "secret"))).isEmpty();
    }

    @Test
    @DisplayName("toString() ne révèle jamais le mot de passe")
    void toString_shouldMaskPassword() {
        assertThat(new LoginRequest("joueur@estlc.cm", "Secret#2026").toString())
                .doesNotContain("Secret#2026")
                .contains("****");
    }
}
