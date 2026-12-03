package com.exemple.kmerquiz.repository;

import com.exemple.kmerquiz.entity.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tâche 5.2 – recherche partielle « Containing ».
 * Équivalent de findAllByPseudoUserOrEmailUserContainingIgnoreCase : dans ce projet
 * c'est CategoryRepository.findByNameContainingIgnoreCase.
 */
@DataJpaTest
@ActiveProfiles("test")
class CategoryRepositoryTest {

    @Autowired CategoryRepository categoryRepository;

    private static Category category(String name) {
        Category c = new Category();
        c.setName(name);
        return c;
    }

    @BeforeEach
    void setUp() {
        categoryRepository.saveAll(List.of(category("Histoire"), category("Géographie"), category("Histoire africaine")));
    }

    @ParameterizedTest(name = "jeton \"{0}\" -> {1} résultat(s)")
    @CsvSource({"histoire, 2", "AFRI, 1", "graph, 1", "sport, 0"})
    @DisplayName("findByNameContainingIgnoreCase : recherche partielle, insensible à la casse")
    void findByNameContainingIgnoreCase_shouldMatchPartially(String token, int expected) {
        assertThat(categoryRepository.findByNameContainingIgnoreCase(token)).hasSize(expected);
    }

    @ParameterizedTest(name = "\"{0}\" existe : {1}")
    @CsvSource({"Histoire, true", "histoire, false", "Sport, false"})
    @DisplayName("existsByName compare le nom à l'identique (sensible à la casse)")
    void existsByName_shouldCompareExactly(String name, boolean expected) {
        assertThat(categoryRepository.existsByName(name)).isEqualTo(expected);
    }
}
