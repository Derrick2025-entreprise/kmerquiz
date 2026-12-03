package com.exemple.kmerquiz;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tâche 7.1 – scénario complet sur H2, avec le vrai JwtFilter et de vrais jetons.
 * Adaptation : pas de partie (Party) dans ce projet ; le créateur du quiz est
 * l'utilisateur du jeton, il n'est donc pas envoyé dans le corps.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class KmerQuizScenarioIT {

    @Autowired MockMvc mockMvc;

    private static final String REGISTER = """
        {"pseudo":"joueur237","email":"joueur237@estlc.cm","phone":"699123456",
         "password":"Secret#2026"}
        """;

    @Test
    @DisplayName("Inscription → création de quiz → top des quiz")
    void fullScenario() throws Exception {
        // 1. Inscription (renvoie directement les jetons)
        String reg = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(REGISTER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("PLAYER"))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(reg, "$.accessToken");
        Integer idUser = JsonPath.read(reg, "$.user.idUser");

        // 2. Création d'un quiz
        String quiz = """
            {"title":"Capitales africaines","totalScore":100,"scoreMin":40,
             "nbreQuestion":10,"time":"00:15:00"}
            """;
        mockMvc.perform(post("/api/quizzes").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(quiz))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("IN_STANDBY"))
                .andExpect(jsonPath("$.idCreator").value(idUser))
                .andExpect(jsonPath("$.beginDate").isNotEmpty());

        // 3. Top des quiz
        mockMvc.perform(get("/api/quizzes/top").param("n", "1").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Capitales africaines"));
    }
}
