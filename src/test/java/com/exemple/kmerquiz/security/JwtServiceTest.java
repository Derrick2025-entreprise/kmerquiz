package com.exemple.kmerquiz.security;

import com.exemple.kmerquiz.entity.User;
import com.exemple.kmerquiz.entity.enums.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Partie 3 – JwtService n'a besoin d'aucun mock : on l'instancie avec son constructeur.
 * Adaptation : le constructeur prend aussi la durée du refresh token et
 * generateAccessToken attend un UserPrincipal (le sujet du jeton est l'e-mail).
 */
class JwtServiceTest {
    private static final String SECRET = "dGVzdC1zZWNyZXQta21lcnF1aXotZXN0bGMtMjAyNi1vaw==";
    private static final String OTHER_SECRET = "YXV0cmUtc2VjcmV0LXBvdXItdGVzdGVyLXNpZ25hdHVyZSEh";

    private final JwtService jwtService = new JwtService(SECRET, 60_000, 120_000);

    private static UserPrincipal joueur() {
        User user = new User();
        user.setIdUser(1L);
        user.setPseudo("joueur237");
        user.setEmail("joueur237@estlc.cm");
        user.setRole(Role.PLAYER);
        return new UserPrincipal(user);
    }

    @Test
    @DisplayName("Un jeton généré est valide et contient l'e-mail de l'utilisateur")
    void generatedToken_shouldBeValid_andContainUsername() {
        String token = jwtService.generateAccessToken(joueur());
        assertThat(jwtService.validateToken(token)).isTrue();
        assertThat(jwtService.getUsernameFromToken(token)).isEqualTo("joueur237@estlc.cm");
        assertThat(jwtService.isAccessToken(token)).isTrue();
    }

    @Test
    @DisplayName("Un jeton expiré est rejeté")
    void expiredToken_shouldBeRejected() {
        JwtService expired = new JwtService(SECRET, -1_000, -1_000); // déjà expiré
        assertThat(jwtService.validateToken(expired.generateAccessToken(joueur()))).isFalse();
    }

    @Test
    @DisplayName("Un jeton signé avec une autre clé est rejeté")
    void tokenSignedWithOtherSecret_shouldBeRejected() {
        JwtService other = new JwtService(OTHER_SECRET, 60_000, 120_000);
        assertThat(jwtService.validateToken(other.generateAccessToken(joueur()))).isFalse();
    }

    @Test
    @DisplayName("Un jeton modifié d'un caractère est rejeté")
    void tamperedToken_shouldBeRejected() {
        String token = jwtService.generateAccessToken(joueur());
        int i = token.lastIndexOf('.') + 5; // un caractère de la signature
        char replacement = token.charAt(i) == 'A' ? 'B' : 'A';
        String tampered = token.substring(0, i) + replacement + token.substring(i + 1);
        assertThat(jwtService.validateToken(tampered)).isFalse();
    }

    @Test
    @DisplayName("La chaîne \"abc\" est rejetée")
    void garbage_shouldBeRejected() {
        assertThat(jwtService.validateToken("abc")).isFalse();
    }

    @Test
    @DisplayName("La chaîne vide est rejetée (false, pas d'exception)")
    void emptyString_shouldBeRejected() {
        assertThat(jwtService.validateToken("")).isFalse();
    }

    @Test
    @DisplayName("Un refresh token n'est pas un access token")
    void refreshToken_shouldNotBeAccessToken() {
        String refresh = jwtService.generateRefreshToken(joueur());
        assertThat(jwtService.isRefreshToken(refresh)).isTrue();
        assertThat(jwtService.isAccessToken(refresh)).isFalse();
    }
}
