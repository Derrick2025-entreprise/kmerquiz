package com.exemple.kmerquiz;

import com.exemple.kmerquiz.entity.User;
import com.exemple.kmerquiz.entity.enums.Role;
import com.exemple.kmerquiz.security.JwtService;
import com.exemple.kmerquiz.security.UserPrincipal;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tâche 7.2 – SecurityIT. Chaque test crée son propre joueur (e-mail unique) :
 * aucun test ne dépend d'un autre ni de l'ordre d'exécution.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityIT {

    private static final String OTHER_SECRET = "YXV0cmUtc2VjcmV0LXBvdXItdGVzdGVyLXNpZ25hdHVyZSEh";

    @Autowired MockMvc mockMvc;

    private static String uniqueEmail() {
        return "joueur-" + UUID.randomUUID() + "@estlc.cm";
    }

    private static String registerBody(String email, String extra) {
        return """
            {"pseudo":"joueur","email":"%s","password":"Secret#2026"%s}
            """.formatted(email, extra);
    }

    /** Inscrit un joueur et renvoie son access token. */
    private String playerToken() throws Exception {
        String body = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody(uniqueEmail(), "")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    @Test
    @DisplayName("Aucun jeton -> 401")
    void noToken_shouldBeRejected() throws Exception {
        mockMvc.perform(get("/api/users")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Jeton signé avec une autre clé -> 401")
    void tokenSignedWithOtherKey_shouldBeRejected() throws Exception {
        User admin = new User();
        admin.setIdUser(1L);
        admin.setEmail("admin@kmerquiz.test");
        admin.setRole(Role.ADMIN);
        String forged = new JwtService(OTHER_SECRET, 60_000, 60_000).generateAccessToken(new UserPrincipal(admin));

        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + forged))
               .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("En-tête sans le préfixe \"Bearer \" -> 401")
    void headerWithoutBearerPrefix_shouldBeRejected() throws Exception {
        mockMvc.perform(get("/api/quizzes").header("Authorization", playerToken()))
               .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Mauvais mot de passe -> 401")
    void badPassword_shouldReturn401() throws Exception {
        String email = uniqueEmail();
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(registerBody(email, "")))
               .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"mauvais\"}".formatted(email)))
               .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("E-mail déjà utilisé -> 409")
    void duplicateEmail_shouldReturn409() throws Exception {
        String email = uniqueEmail();
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(registerBody(email, "")))
               .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(registerBody(email, "")))
               .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Inscription publique avec \"role\":\"ADMIN\" -> 201 avec PLAYER")
    void publicRegisterAsAdmin_shouldCreatePlayer() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody(uniqueEmail(), ",\"role\":\"ADMIN\"")))
               .andExpect(status().isCreated())
               .andExpect(jsonPath("$.user.role").value("PLAYER"));
    }

    @Test
    @DisplayName("Un PLAYER ne peut pas lister les utilisateurs (user:read) -> 403")
    void playerListingUsers_shouldBeForbidden() throws Exception {
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + playerToken()))
               .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Un PLAYER ne peut pas supprimer une catégorie (category:delete) -> 403")
    void playerDeletingCategory_shouldBeForbidden() throws Exception {
        mockMvc.perform(delete("/api/categories/1").header("Authorization", "Bearer " + playerToken()))
               .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Tâche 8.3 règle 6 : un PLAYER ne peut pas valider un quiz (403), un ADMIN oui (200)")
    void onlyAdmin_canValidateQuiz() throws Exception {
        String player = playerToken();
        String quiz = mockMvc.perform(post("/api/quizzes").header("Authorization", "Bearer " + player)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Quiz à valider\",\"totalScore\":100,\"scoreMin\":50,\"nbreQuestion\":5}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer idQuiz = JsonPath.read(quiz, "$.idQuiz");

        mockMvc.perform(patch("/api/quizzes/{id}/validate", idQuiz).header("Authorization", "Bearer " + player))
               .andExpect(status().isForbidden());

        // compte administrateur créé au démarrage par AdminInitializer (valeurs de src/test/resources/application.properties)
        String login = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@kmerquiz.test\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String admin = JsonPath.read(login, "$.accessToken");

        mockMvc.perform(patch("/api/quizzes/{id}/validate", idQuiz).header("Authorization", "Bearer " + admin))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.validated").value(true));
        mockMvc.perform(patch("/api/quizzes/{id}/validate", idQuiz).header("Authorization", "Bearer " + admin))
               .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Actuator loggers par un PLAYER -> 403")
    void playerOnActuatorLoggers_shouldBeForbidden() throws Exception {
        mockMvc.perform(get("/actuator/loggers").header("Authorization", "Bearer " + playerToken()))
               .andExpect(status().isForbidden());
    }
}
