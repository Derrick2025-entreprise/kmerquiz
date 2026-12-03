package com.exemple.kmerquiz.controllers;

import com.exemple.kmerquiz.dto.CategoryDto;
import com.exemple.kmerquiz.exceptions.DuplicateResourceException;
import com.exemple.kmerquiz.exceptions.ResourceNotFoundException;
import com.exemple.kmerquiz.security.JwtService;
import com.exemple.kmerquiz.security.RestAuthHandlers;
import com.exemple.kmerquiz.security.SecurityConfig;
import com.exemple.kmerquiz.security.UserPrincipalService;
import com.exemple.kmerquiz.services.CategoryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tâche 6.3 – équivalent de PartyControllerTest (le projet n'a pas de Party).
 * Nommé *WebMvcTest pour ne pas le confondre avec CategoryControllerTests, test d'intégration existant.
 */
@WebMvcTest(CategoryController.class)
@Import({SecurityConfig.class, RestAuthHandlers.class})
class CategoryControllerWebMvcTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean CategoryService categoryService;
    @MockitoBean JwtService jwtService;
    @MockitoBean UserPrincipalService userPrincipalService;

    @Test
    @WithMockUser(authorities = "category:read")
    @DisplayName("GET /api/categories -> 200 avec la liste")
    void getAll_shouldReturn200() throws Exception {
        when(categoryService.getAll(null)).thenReturn(List.of(new CategoryDto(1L, "Histoire", null)));

        mockMvc.perform(get("/api/categories"))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[0].name").value("Histoire"));
    }

    @Test
    @WithMockUser(authorities = "category:read")
    @DisplayName("GET /api/categories/9 absente -> 404")
    void getById_shouldReturn404_whenAbsent() throws Exception {
        when(categoryService.getById(9L)).thenThrow(new ResourceNotFoundException("Catégorie non trouvée avec l'id : 9"));

        mockMvc.perform(get("/api/categories/9"))
               .andExpect(status().isNotFound())
               .andExpect(jsonPath("$.message").value("Catégorie non trouvée avec l'id : 9"));
    }

    @Test
    @WithMockUser(authorities = "category:create")
    @DisplayName("POST avec un nom déjà utilisé -> 409")
    void create_shouldReturn409_whenDuplicate() throws Exception {
        when(categoryService.create(any())).thenThrow(new DuplicateResourceException("Une catégorie existe déjà avec le nom : Histoire"));

        mockMvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Histoire\"}"))
               .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(authorities = "category:create")
    @DisplayName("POST sans nom -> 400, le service n'est pas appelé")
    void create_shouldReturn400_whenNameIsBlank() throws Exception {
        mockMvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.errors.name").exists());
        verifyNoInteractions(categoryService);
    }

    @Test
    @WithMockUser(authorities = "category:read")
    @DisplayName("Un PLAYER (sans category:create) ne peut pas créer -> 403")
    void create_shouldReturn403_withoutPermission() throws Exception {
        mockMvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Sport\"}"))
               .andExpect(status().isForbidden());
        verifyNoInteractions(categoryService);
    }

    @Test
    @WithMockUser(authorities = "category:delete")
    @DisplayName("DELETE /api/categories/2 -> 204 et appel de delete(2)")
    void delete_shouldReturn204() throws Exception {
        mockMvc.perform(delete("/api/categories/2"))
               .andExpect(status().isNoContent());
        verify(categoryService).delete(2L);
    }
}
