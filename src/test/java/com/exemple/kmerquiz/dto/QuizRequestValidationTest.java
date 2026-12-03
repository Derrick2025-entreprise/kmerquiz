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
 * Tâche 4.1 – équivalent de QuizRequestDTOValidationTest.
 * Contraintes réelles de QuizRequest : @NotBlank title, @PositiveOrZero totalScore et
 * scoreMin, @Positive nbreQuestion. Le projet n'a ni @Size sur le titre, ni contrainte
 * sur la date de début, ni idUser/codeParty dans le DTO.
 */
class QuizRequestValidationTest {
    private static Validator validator;

    @BeforeAll
    static void init() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private static QuizRequest quiz(String title, Double totalScore, Double scoreMin, Integer nbreQuestion) {
        return new QuizRequest(title, null, null, null, totalScore, scoreMin, nbreQuestion, null, null);
    }

    static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of("titre vide", quiz("   ", 100.0, 0.0, 10), "title"),
                Arguments.of("titre absent", quiz(null, 100.0, 0.0, 10), "title"),
                Arguments.of("score total négatif", quiz("Quiz valide", -1.0, 0.0, 10), "totalScore"),
                Arguments.of("score minimum négatif", quiz("Quiz valide", 100.0, -5.0, 10), "scoreMin"),
                Arguments.of("aucune question", quiz("Quiz valide", 100.0, 0.0, 0), "nbreQuestion")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRequests")
    void shouldReportViolationOnExpectedField(String cas, QuizRequest dto, String champ) {
        Set<ConstraintViolation<QuizRequest>> violations = validator.validate(dto);
        assertThat(violations)
                .extracting(v -> v.getPropertyPath().toString())
                .containsExactly(champ);
    }

    @Test
    @DisplayName("Une requête valide ne produit aucune violation")
    void validRequest_shouldHaveNoViolation() {
        assertThat(validator.validate(quiz("Quiz valide", 100.0, 0.0, 10))).isEmpty();
    }
}
