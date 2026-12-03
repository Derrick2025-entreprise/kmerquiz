package com.exemple.kmerquiz.controllers;

import com.exemple.kmerquiz.dto.AuthResponse;
import com.exemple.kmerquiz.dto.UserResponse;
import com.exemple.kmerquiz.entity.enums.Role;
import com.exemple.kmerquiz.security.JwtService;
import com.exemple.kmerquiz.security.RestAuthHandlers;
import com.exemple.kmerquiz.security.SecurityConfig;
import com.exemple.kmerquiz.security.UserPrincipalService;
import com.exemple.kmerquiz.services.AuthService;
import com.exemple.kmerquiz.services.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tâche 6.3 – AuthControllerTest.
 * Adaptation : AuthController délègue à AuthService (qui appelle l'AuthenticationManager).
 * On simule donc AuthService : une BadCredentialsException levée par le manager remonte telle quelle.
 */
@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, RestAuthHandlers.class})
class AuthControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean AuthService authService;
    @MockitoBean UserService userService;
    @MockitoBean JwtService jwtService;
    @MockitoBean UserPrincipalService userPrincipalService;

    private static final String LOGIN = """
        {"email":"joueur237@estlc.cm","password":"Secret#2026"}
        """;

    @Test
    @DisplayName("Connexion réussie -> 200 et tokenType = Bearer")
    void login_shouldReturn200_withBearerToken() throws Exception {
        UserResponse user = new UserResponse(1L, "joueur237", "joueur237@estlc.cm", null, null,
                Role.PLAYER, LocalDate.now());
        when(authService.login(any())).thenReturn(new AuthResponse("access", "refresh", "Bearer", 3600, user));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.tokenType").value("Bearer"))
               .andExpect(jsonPath("$.user.pseudo").value("joueur237"));
    }

    @Test
    @DisplayName("Mauvais mot de passe -> 401 et message générique")
    void login_shouldReturn401_whenBadCredentials() throws Exception {
        when(authService.login(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN))
               .andExpect(status().isUnauthorized())
               .andExpect(jsonPath("$.message").value("Email ou mot de passe incorrect"));
    }

    @Test
    @DisplayName("Corps vide -> 400, le service n'est pas appelé")
    void login_shouldReturn400_whenBodyIsEmpty() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(""))
               .andExpect(status().isBadRequest());
        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("Champs manquants -> 400 avec le détail par champ")
    void login_shouldReturn400_whenFieldsAreMissing() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.errors.email").exists())
               .andExpect(jsonPath("$.errors.password").exists());
        verifyNoInteractions(authService);
    }
}
