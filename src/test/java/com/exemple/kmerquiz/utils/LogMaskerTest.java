package com.exemple.kmerquiz.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tâche 3.2 – équivalent de GeneratorTest.
 * Le projet n'a pas de classe Generator (les identifiants sont des Long générés
 * par la base). On teste à la place l'autre utilitaire sans dépendance : LogMasker.
 */
class LogMaskerTest {

    @Test
    @DisplayName("maskEmail garde la première lettre et le domaine")
    void maskEmail_shouldKeepFirstLetterAndDomain() {
        assertThat(LogMasker.maskEmail("jean.mballa@gmail.com")).isEqualTo("j***@gmail.com");
    }

    @Test
    @DisplayName("maskEmail masque entièrement une valeur sans @")
    void maskEmail_shouldHideEverything_whenNoAt() {
        assertThat(LogMasker.maskEmail("pas-un-email")).isEqualTo("***");
    }

    @Test
    @DisplayName("maskPhone ne laisse voir que les 4 derniers chiffres")
    void maskPhone_shouldKeepLastFourDigits() {
        assertThat(LogMasker.maskPhone("699123456")).isEqualTo("*****3456");
    }

    @Test
    @DisplayName("maskPhone sur un numéro court ne lève pas d'exception")
    void maskPhone_shouldHandleShortNumbers() {
        assertThat(LogMasker.maskPhone("12")).isEqualTo("12");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @DisplayName("null et chaîne vide sont renvoyés tels quels")
    void nullOrEmpty_shouldBeReturnedUnchanged(String value) {
        assertThat(LogMasker.maskEmail(value)).isEqualTo(value);
        assertThat(LogMasker.maskPhone(value)).isEqualTo(value);
    }
}
