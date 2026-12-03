package com.exemple.kmerquiz.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tâche 4.2 – équivalent de UserRequestDTO : UserRegisterRequest.
 * Contraintes réelles : @NotBlank pseudo, @NotBlank @Email email, @NotBlank @Size(min = 6) password.
 * Le pseudo et le téléphone n'ont pas de contrainte de longueur dans ce projet.
 */
class UserRegisterRequestValidationTest {
    private static Validator validator;

    @BeforeAll
    static void init() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private static UserRegisterRequest user(String pseudo, String email, String password) {
        return new UserRegisterRequest(pseudo, email, "699123456", null, password);
    }

    static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of("pseudo vide", user("", "joueur@estlc.cm", "Secret#2026"), "pseudo"),
                Arguments.of("e-mail mal formé", user("joueur237", "joueur.estlc.cm", "Secret#2026"), "email"),
                Arguments.of("e-mail absent", user("joueur237", null, "Secret#2026"), "email"),
                Arguments.of("mot de passe de 5 caractères", user("joueur237", "joueur@estlc.cm", "12345"), "password")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRequests")
    void shouldReportViolationOnExpectedField(String cas, UserRegisterRequest dto, String champ) {
        Set<ConstraintViolation<UserRegisterRequest>> violations = validator.validate(dto);
        assertThat(violations)
                .extracting(v -> v.getPropertyPath().toString())
                .containsExactly(champ);
    }

    @Test
    @DisplayName("Question 4.1 : mot de passe null -> violation (grâce à @NotBlank, @Size seul ne suffirait pas)")
    void nullPassword_shouldBeRejected() {
        Set<ConstraintViolation<UserRegisterRequest>> violations =
                validator.validate(user("joueur237", "joueur@estlc.cm", null));
        assertThat(violations)
                .extracting(v -> v.getPropertyPath().toString())
                .containsExactly("password");
    }

    @Test
    @DisplayName("Une inscription valide ne produit aucune violation")
    void validRequest_shouldHaveNoViolation() {
        assertThat(validator.validate(user("joueur237", "joueur@estlc.cm", "Secret#2026"))).isEmpty();
    }
}
