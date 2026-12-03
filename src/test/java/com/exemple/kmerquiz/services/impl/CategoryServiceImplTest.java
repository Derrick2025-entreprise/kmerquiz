package com.exemple.kmerquiz.services.impl;

import com.exemple.kmerquiz.dto.CategoryDto;
import com.exemple.kmerquiz.entity.Category;
import com.exemple.kmerquiz.exceptions.DuplicateResourceException;
import com.exemple.kmerquiz.exceptions.ResourceNotFoundException;
import com.exemple.kmerquiz.mappers.CategoryMapper;
import com.exemple.kmerquiz.repository.CategoryRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tâche 2.3 – équivalent de PartyServiceTest.
 * Le projet n'a pas de Party : on teste CategoryServiceImpl, le service du package
 * services.impl (équivalent de services.implementations dans le TP).
 */
@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock CategoryRepository categoryRepository;
    @Mock CategoryMapper categoryMapper;
    @InjectMocks CategoryServiceImpl categoryService;

    private Category category(Long id, String name) {
        Category c = new Category();
        c.setIdCategory(id);
        c.setName(name);
        c.setDescription("Description " + name);
        return c;
    }

    @Test
    @DisplayName("create : l'identifiant envoyé par le client est ignoré (généré par la base)")
    void create_shouldIgnoreClientId() {
        CategoryDto dto = new CategoryDto(42L, "Histoire", "Histoire du Cameroun");
        when(categoryRepository.existsByName("Histoire")).thenReturn(false);
        when(categoryMapper.toEntity(dto)).thenReturn(category(42L, "Histoire"));
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        categoryService.create(dto);

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository).save(captor.capture());
        assertThat(captor.getValue().getIdCategory()).isNull();
    }

    @Test
    @DisplayName("create : nom déjà utilisé -> DuplicateResourceException, save jamais appelé")
    void create_shouldRefuse_whenNameExists() {
        when(categoryRepository.existsByName("Histoire")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.create(new CategoryDto(null, "Histoire", null)))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Une catégorie existe déjà avec le nom : Histoire");
        verify(categoryRepository, never()).save(any());
    }

    @Test
    @DisplayName("delete : catégorie existante -> delete appelé une fois")
    void delete_shouldDelete_whenCategoryExists() {
        Category histoire = category(1L, "Histoire");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(histoire));

        categoryService.delete(1L);

        verify(categoryRepository, times(1)).delete(histoire);
    }

    @Test
    @DisplayName("delete : catégorie absente -> ResourceNotFoundException, delete jamais appelé")
    void delete_shouldThrow_whenCategoryIsAbsent() {
        when(categoryRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.delete(9L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Catégorie non trouvée avec l'id : 9");
        verify(categoryRepository, never()).delete(any());
    }

    @Test
    @DisplayName("getAll : sans filtre on lit tout, avec filtre on cherche par nom")
    void getAll_shouldUseNameFilter_onlyWhenProvided() {
        when(categoryRepository.findByNameContainingIgnoreCase("his")).thenReturn(List.of());

        categoryService.getAll("his");

        verify(categoryRepository).findByNameContainingIgnoreCase("his");
        verify(categoryRepository, never()).findAll();
    }

    @Test
    @DisplayName("update : nom et description modifiés, l'identifiant ne change pas")
    void update_shouldChangeNameAndDescription() {
        Category histoire = category(1L, "Histoire");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(histoire));
        when(categoryRepository.existsByName("Géographie")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        categoryService.update(1L, new CategoryDto(99L, "Géographie", "Cartes et capitales"));

        assertThat(histoire.getIdCategory()).isEqualTo(1L);
        assertThat(histoire.getName()).isEqualTo("Géographie");
        assertThat(histoire.getDescription()).isEqualTo("Cartes et capitales");
    }
}
