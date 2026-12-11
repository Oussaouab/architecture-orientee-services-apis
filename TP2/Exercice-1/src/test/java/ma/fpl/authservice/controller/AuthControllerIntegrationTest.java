package ma.fpl.authservice.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Test
    void loginAdminEtUser_accesRbacEtErreurs401_403_400_405() throws Exception {
        // 1. Connexion ADMIN
        MvcResult adminLogin = mockMvc.perform(post("/Login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "admin", "password": "admin123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.Access_Token").isNotEmpty())
                .andExpect(jsonPath("$.Refresh_Token").isNotEmpty())
                .andExpect(jsonPath("$.token_type").value("Bearer"))
                .andReturn();

        JsonNode adminJson = objectMapper.readTree(adminLogin.getResponse().getContentAsString());
        String adminAccess = adminJson.get("Access_Token").asText();
        String adminRefresh = adminJson.get("Refresh_Token").asText();

        // 2. Connexion USER
        MvcResult userLogin = mockMvc.perform(post("/Login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "user", "password": "user123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.Access_Token").isNotEmpty())
                .andExpect(jsonPath("$.Refresh_Token").isNotEmpty())
                .andReturn();

        JsonNode userJson = objectMapper.readTree(userLogin.getResponse().getContentAsString());
        String userAccess = userJson.get("Access_Token").asText();

        // 3. Mauvais mot de passe et utilisateur inconnu -> 401
        mockMvc.perform(post("/Login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "admin", "password": "wrong"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(post("/Login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "inconnu", "password": "password"}
                                """))
                .andExpect(status().isUnauthorized());

        // 4. Requête invalide -> 400 ; méthode non autorisée -> 405
        mockMvc.perform(post("/Login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "", "password": ""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/Login"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));

        // 5. Accès anonyme refusé -> 401
        mockMvc.perform(get("/api/test/authenticated"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 6. Accès authentifié ADMIN et USER -> 200
        mockMvc.perform(get("/api/test/authenticated")
                        .header("Authorization", "Bearer " + adminAccess))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"));

        mockMvc.perform(get("/api/test/authenticated")
                        .header("Authorization", "Bearer " + userAccess))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("user"));

        // 7. Accès ADMIN autorisé (200) et USER refusé (403)
        mockMvc.perform(get("/api/test/admin")
                        .header("Authorization", "Bearer " + adminAccess))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"));

        mockMvc.perform(get("/api/test/admin")
                        .header("Authorization", "Bearer " + userAccess))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 8. Refresh Token utilisé comme Bearer Token -> 401
        mockMvc.perform(get("/api/test/authenticated")
                        .header("Authorization", "Bearer " + adminRefresh))
                .andExpect(status().isUnauthorized());

        // 9. Token falsifié -> 401
        String tampered = adminAccess.substring(0, adminAccess.length() - 4) + "ZZZZ";
        mockMvc.perform(get("/api/test/authenticated")
                        .header("Authorization", "Bearer " + tampered))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreToken_renouvellementValideEtRejetsEtExpiration() throws Exception {
        MvcResult login = mockMvc.perform(post("/Login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "admin", "password": "admin123"}
                                """))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(login.getResponse().getContentAsString());
        String initialAccess = loginJson.get("Access_Token").asText();
        String refresh = loginJson.get("Refresh_Token").asText();

        // Renouvellement valide sans envoyer l'ancien Access Token -> 200 + nouveau Access Token utilisable
        MvcResult refreshed = mockMvc.perform(post("/RefreToken")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"Refresh_Token": "%s"}
                                """.formatted(refresh)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.Access_Token").isNotEmpty())
                .andExpect(jsonPath("$.Refresh_Token").value(refresh))
                .andExpect(jsonPath("$.token_type").value("Bearer"))
                .andReturn();

        String newAccess = objectMapper.readTree(refreshed.getResponse().getContentAsString()).get("Access_Token").asText();
        assertNotEquals(initialAccess, newAccess);

        mockMvc.perform(get("/api/test/admin")
                        .header("Authorization", "Bearer " + newAccess))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"));

        // Access Token rejeté sur /RefreToken -> 401
        mockMvc.perform(post("/RefreToken")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"Refresh_Token": "%s"}
                                """.formatted(initialAccess)))
                .andExpect(status().isUnauthorized());

        // Refresh Token manquant -> 400
        mockMvc.perform(post("/RefreToken")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        // Access Token expiré rejeté sur ressource protégée -> 401, mais Refresh Token reste fonctionnel
        String expiredAccess = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(SignatureAlgorithm.RS256).build(),
                JwtClaimsSet.builder()
                        .id(UUID.randomUUID().toString())
                        .issuer("http://localhost:9001")
                        .subject("admin")
                        .audience(List.of("tp2-banque-api"))
                        .issuedAt(Instant.now().minusSeconds(600))
                        .expiresAt(Instant.now().minusSeconds(60))
                        .claim("roles", List.of("ADMIN"))
                        .claim("token_type", "access")
                        .build()
        )).getTokenValue();

        mockMvc.perform(get("/api/test/authenticated")
                        .header("Authorization", "Bearer " + expiredAccess))
                .andExpect(status().isUnauthorized());

        // Refresh Token expiré -> 401
        String expiredRefresh = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(SignatureAlgorithm.RS256).build(),
                JwtClaimsSet.builder()
                        .id(UUID.randomUUID().toString())
                        .issuer("http://localhost:9001")
                        .subject("admin")
                        .issuedAt(Instant.now().minusSeconds(600))
                        .expiresAt(Instant.now().minusSeconds(60))
                        .claim("token_type", "refresh")
                        .build()
        )).getTokenValue();

        mockMvc.perform(post("/RefreToken")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"Refresh_Token": "%s"}
                                """.formatted(expiredRefresh)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void swaggerEtOpenApi_sontPublicsEtDocumententBearerAuth() throws Exception {
        MvcResult apiDocs = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn();

        String body = apiDocs.getResponse().getContentAsString();
        assertTrue(body.contains("/Login"));
        assertTrue(body.contains("/RefreToken"));
        assertTrue(body.contains("bearerAuth"));
        assertFalse(body.contains("BEGIN PRIVATE KEY"));

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
