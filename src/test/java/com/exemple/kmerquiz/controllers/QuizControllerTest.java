package com.exemple.kmerquiz.controllers;

import com.exemple.kmerquiz.dto.QuizDto;
import com.exemple.kmerquiz.entity.enums.StatusQuiz;
import com.exemple.kmerquiz.exceptions.BusinessRuleException;
import com.exemple.kmerquiz.exceptions.DuplicateResourceException;
import com.exemple.kmerquiz.exceptions.ResourceNotFoundException;
import com.exemple.kmerquiz.security.JwtService;
import com.exemple.kmerquiz.security.RestAuthHandlers;
import com.exemple.kmerquiz.security.SecurityConfig;
import com.exemple.kmerquiz.security.UserPrincipalService;
import com.exemple.kmerquiz.services.QuizService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tâche 6.1 / 6.2 – QuizControllerTest.
 * Adaptations : routes /api/quizzes (sans v1) ; RestAuthHandlers est importé car SecurityConfig
 * en dépend ; les autorités sont les chaînes de permission ("quiz:read"...), d'où
 * @WithMockUser(authorities = ...) ; les erreurs renvoient {"message": ...} et non un ProblemDetail.
 */
@WebMvcTest(QuizController.class)
@Import({SecurityConfig.class, RestAuthHandlers.class})
class QuizControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean QuizService quizService;
    @MockitoBean JwtService jwtService;
    @MockitoBean UserPrincipalService userPrincipalService;

    private static final String VALID_BODY = """
        {"title":"Culture Cameroun","totalScore":100,"scoreMin":50,
         "nbreQuestion":10,"time":"00:15:00"}
        """;

    private QuizDto dto(long id) {
        return new QuizDto(id, "Culture Cameroun", null, null, null, 100.0, 50.0, 10, null,
                StatusQuiz.IN_STANDBY, 1L, "joueur237", 0, false);
    }

    @Test
    @WithMockUser(authorities = "quiz:read")
    @DisplayName("GET /api/quizzes/1 -> 200 et JSON du quiz")
    void getById_shouldReturn200AndJson() throws Exception {
        when(quizService.getById(1L)).thenReturn(dto(1L));

        mockMvc.perform(get("/api/quizzes/1"))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.idQuiz").value(1))
               .andExpect(jsonPath("$.title").value("Culture Cameroun"));
    }

    @Test
    @WithMockUser(authorities = "quiz:read")
    @DisplayName("GET /api/quizzes/99 absent -> 404 avec le message du service")
    void getById_shouldReturn404_whenAbsent() throws Exception {
        when(quizService.getById(99L)).thenThrow(new ResourceNotFoundException("Quiz non trouvé avec l'id 99"));

        mockMvc.perform(get("/api/quizzes/99"))
               .andExpect(status().isNotFound())
               .andExpect(jsonPath("$.message").value("Quiz non trouvé avec l'id 99"));
    }

    @Test
    @WithMockUser(authorities = "quiz:create")
    @DisplayName("POST /api/quizzes valide -> 201")
    void create_shouldReturn201() throws Exception {
        when(quizService.create(any())).thenReturn(dto(7L));

        mockMvc.perform(post("/api/quizzes").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
               .andExpect(status().isCreated())
               .andExpect(jsonPath("$.idQuiz").value(7));
    }

    @Test
    @WithMockUser(authorities = "quiz:create")
    @DisplayName("POST /api/quizzes sans titre -> 400, le service n'est pas appelé")
    void create_shouldReturn400_andNotCallService_whenTitleIsBlank() throws Exception {
        String body = VALID_BODY.replace("Culture Cameroun", "");

        mockMvc.perform(post("/api/quizzes").contentType(MediaType.APPLICATION_JSON).content(body))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.errors.title").exists());
        verifyNoInteractions(quizService);
    }

    @Test
    @DisplayName("Sans authentification -> 401")
    void anyEndpoint_shouldBeRefused_withoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/quizzes"))
               .andExpect(status().isUnauthorized()); // 401 grâce à l'AuthenticationEntryPoint (TP Journalisation, partie 7)
    }

    // ---------- Tâche 6.2 ----------

    @Test
    @WithMockUser(authorities = "quiz:read")
    @DisplayName("GET /api/quizzes/top?n=0 -> 400 (le service lève IllegalArgumentException)")
    void top_shouldReturn400_whenNIsNotPositive() throws Exception {
        when(quizService.findTopQuiz(0)).thenThrow(new IllegalArgumentException("n doit être strictement positif"));

        mockMvc.perform(get("/api/quizzes/top").param("n", "0"))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.message").value("n doit être strictement positif"));
    }

    @Test
    @WithMockUser(authorities = "quiz:read")
    @DisplayName("GET /api/quizzes/top?n=2 -> 200 avec la liste")
    void top_shouldReturn200() throws Exception {
        when(quizService.findTopQuiz(2)).thenReturn(List.of(dto(1L), dto(2L)));

        mockMvc.perform(get("/api/quizzes/top").param("n", "2"))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    @WithMockUser(authorities = "quiz:read")
    @DisplayName("GET /api/quizzes?status=INCONNU -> erreur client, le service n'est pas appelé")
    void search_shouldReturnClientError_whenStatusIsUnknown() throws Exception {
        mockMvc.perform(get("/api/quizzes").param("status", "INCONNU"))
               .andExpect(status().is4xxClientError());
        verifyNoInteractions(quizService);
    }

    @Test
    @WithMockUser(authorities = "quiz:delete")
    @DisplayName("DELETE /api/quizzes/3 -> 204 et appel de delete(3)")
    void delete_shouldReturn204_andCallService() throws Exception {
        mockMvc.perform(delete("/api/quizzes/3"))
               .andExpect(status().isNoContent());
        verify(quizService).delete(3L);
    }

    // ---------- Tâche 8.3 – TDD : PATCH /api/quizzes/{id}/validate ----------

    @Test
    @WithMockUser(authorities = "quiz:validate")
    @DisplayName("PATCH validate : succès -> 200 avec le quiz validé")
    void validate_shouldReturn200() throws Exception {
        QuizDto validated = new QuizDto(5L, "Culture Cameroun", null, null, null, 100.0, 50.0, 10, null,
                StatusQuiz.IN_STANDBY, 1L, "joueur237", 0, true);
        when(quizService.validate(5L)).thenReturn(validated);

        mockMvc.perform(patch("/api/quizzes/5/validate"))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.validated").value(true));
    }

    @Test
    @WithMockUser(authorities = "quiz:validate")
    @DisplayName("PATCH validate : quiz inexistant -> 404")
    void validate_shouldReturn404_whenAbsent() throws Exception {
        when(quizService.validate(99L)).thenThrow(new ResourceNotFoundException("Quiz non trouvé avec l'id 99"));

        mockMvc.perform(patch("/api/quizzes/99/validate")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "quiz:validate")
    @DisplayName("PATCH validate : déjà validé -> 409")
    void validate_shouldReturn409_whenAlreadyValidated() throws Exception {
        when(quizService.validate(5L)).thenThrow(new DuplicateResourceException("Le quiz 5 est déjà validé"));

        mockMvc.perform(patch("/api/quizzes/5/validate")).andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(authorities = "quiz:validate")
    @DisplayName("PATCH validate : quiz terminé ou scores incohérents -> 400")
    void validate_shouldReturn400_whenBusinessRuleIsBroken() throws Exception {
        when(quizService.validate(5L)).thenThrow(new BusinessRuleException("Un quiz terminé ne peut plus être validé"));

        mockMvc.perform(patch("/api/quizzes/5/validate"))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.message").value("Un quiz terminé ne peut plus être validé"));
    }

    @Test
    @WithMockUser(authorities = {"quiz:read", "quiz:create", "quiz:update"})
    @DisplayName("PATCH validate : règle 6, un PLAYER (sans quiz:validate) -> 403")
    void validate_shouldReturn403_forPlayer() throws Exception {
        mockMvc.perform(patch("/api/quizzes/5/validate")).andExpect(status().isForbidden());
        verifyNoInteractions(quizService);
    }

    @Test
    @WithMockUser(authorities = "quiz:read")
    @DisplayName("DELETE sans la permission quiz:delete -> 403")
    void delete_shouldReturn403_withoutPermission() throws Exception {
        mockMvc.perform(delete("/api/quizzes/3"))
               .andExpect(status().isForbidden());
        verifyNoInteractions(quizService);
    }
}
