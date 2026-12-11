package ma.uae.faculte.etudiant;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import ma.uae.faculte.etudiant.dto.RequestEtudiantDto;
import ma.uae.faculte.etudiant.dto.ResponseEtudiantDto;
import ma.uae.faculte.etudiant.entities.FiliereSnapshot;
import ma.uae.faculte.etudiant.repository.EtudiantRepository;
import ma.uae.faculte.etudiant.repository.FiliereSnapshotRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class EtudiantControllerIntegrationTest {

    private static HttpServer jwksServer;
    private static RSAPrivateKey signingKey;
    private static RSAPrivateKey otherKey;
    private static String jwksUri;

    static {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair pair = generator.generateKeyPair();
            signingKey = (RSAPrivateKey) pair.getPrivate();
            RSAPublicKey publicKey = (RSAPublicKey) pair.getPublic();
            otherKey = (RSAPrivateKey) generator.generateKeyPair().getPrivate();

            RSAKey jwk = new RSAKey.Builder(publicKey)
                    .keyID("faculte-key-1")
                    .keyUse(KeyUse.SIGNATURE)
                    .algorithm(JWSAlgorithm.RS256)
                    .build();
            byte[] jwksBytes = new JWKSet(jwk).toString().getBytes(StandardCharsets.UTF_8);

            jwksServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            jwksServer.createContext("/.well-known/jwks.json", exchange -> {
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, jwksBytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(jwksBytes);
                }
            });
            jwksServer.start();
            jwksUri = "http://127.0.0.1:" + jwksServer.getAddress().getPort() + "/.well-known/jwks.json";
        } catch (Exception ex) {
            throw new IllegalStateException("Impossible d'initialiser le serveur JWKS de test", ex);
        }
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.jwks-uri", () -> jwksUri);
    }

    @AfterAll
    static void tearDownServer() {
        if (jwksServer != null) {
            jwksServer.stop(0);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EtudiantRepository etudiantRepository;

    @Autowired
    private FiliereSnapshotRepository snapshotRepository;

    @BeforeEach
    void setUp() {
        etudiantRepository.deleteAll();
        snapshotRepository.deleteAll();
    }

    @Test
    void fullCrudSecurityEnrichmentAndProjectionLifecycle() throws Exception {
        snapshotRepository.save(new FiliereSnapshot(1L, "DCC", "DevOps et Cloud Computing", true));
        snapshotRepository.save(new FiliereSnapshot(2L, "GI", "Génie Informatique", true));
        snapshotRepository.save(new FiliereSnapshot(3L, "OLD", "Filière Supprimée", false));

        String adminToken = signToken("admin", List.of("ADMIN"), "access",
                "http://localhost:9001", List.of("faculte-api"),
                Instant.now().plusSeconds(600), null, signingKey);
        String userToken = signToken("user", List.of("USER"), "access",
                "http://localhost:9001", List.of("faculte-api"),
                Instant.now().plusSeconds(600), null, signingKey);

        // Anonyme -> 401
        mockMvc.perform(get("/api/etudiants"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
        mockMvc.perform(get("/api/etudiants/1"))
                .andExpect(status().isUnauthorized());

        // USER interdit sur POST et GET liste -> 403
        mockMvc.perform(post("/api/etudiants")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestEtudiantDto("EL AMRANI", "Ali", "P123456789", 1L))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        mockMvc.perform(get("/api/etudiants")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        // ADMIN crée -> 201 + objet filiere imbriqué
        MvcResult createRes = mockMvc.perform(post("/api/etudiants")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestEtudiantDto("EL AMRANI", "Ali", "P123456789", 1L))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nom").value("EL AMRANI"))
                .andExpect(jsonPath("$.cne").value("P123456789"))
                .andExpect(jsonPath("$.filiere.id").value(1))
                .andExpect(jsonPath("$.filiere.code").value("DCC"))
                .andExpect(jsonPath("$.filiere.active").value(true))
                .andReturn();
        ResponseEtudiantDto created = objectMapper.readValue(createRes.getResponse().getContentAsString(), ResponseEtudiantDto.class);

        // Consultation par USER et ADMIN -> 200 enrichie
        mockMvc.perform(get("/api/etudiants/" + created.id())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filiere.code").value("DCC"));
        mockMvc.perform(get("/api/etudiants")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].filiere.libelle").value("DevOps et Cloud Computing"));

        // USER interdit sur PUT et DELETE -> 403
        mockMvc.perform(put("/api/etudiants/" + created.id())
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestEtudiantDto("X", "Y", "P123456789", 2L))))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/etudiants/" + created.id())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        // CNE dupliqué -> 409 ; filière absente / inactive -> 409 ; données invalides -> 400 ; inexistant -> 404
        mockMvc.perform(post("/api/etudiants")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestEtudiantDto("AUTRE", "Nom", "p123456789", 1L))))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/etudiants")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestEtudiantDto("AUTRE", "Nom", "P0001", 999L))))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/etudiants")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestEtudiantDto("AUTRE", "Nom", "P0002", 3L))))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/etudiants")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"\",\"prenom\":\"\",\"cne\":\"\",\"filiereId\":null}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/etudiants/abc")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/etudiants/999999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());

        // Modification par ADMIN -> 200
        mockMvc.perform(put("/api/etudiants/" + created.id())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestEtudiantDto("EL AMRANI", "Yassine", "P123456789", 2L))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prenom").value("Yassine"))
                .andExpect(jsonPath("$.filiere.code").value("GI"));

        // Désactivation de la filière 2 : refus sur PUT/POST mais consultation historique toujours possible
        FiliereSnapshot f2 = snapshotRepository.findById(2L).orElseThrow();
        f2.setActive(false);
        snapshotRepository.save(f2);

        mockMvc.perform(put("/api/etudiants/" + created.id())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestEtudiantDto("EL AMRANI", "Bloqué", "P123456789", 2L))))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/etudiants/" + created.id())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prenom").value("Yassine"))
                .andExpect(jsonPath("$.filiere.active").value(false));

        // Suppression par ADMIN -> 204 puis 404
        mockMvc.perform(delete("/api/etudiants/" + created.id())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/etudiants/" + created.id())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidTokensRefreshTokensMissingExpAndFutureNbfMustBeRejectedWith401() throws Exception {
        String refreshToken = signToken("admin", null, "refresh",
                "http://localhost:9001", null, Instant.now().plusSeconds(3600), null, signingKey);
        String expiredToken = signToken("admin", List.of("ADMIN"), "access",
                "http://localhost:9001", List.of("faculte-api"), Instant.now().minusSeconds(120), null, signingKey);
        String noExpToken = signToken("admin", List.of("ADMIN"), "access",
                "http://localhost:9001", List.of("faculte-api"), null, null, signingKey);
        String futureNbfToken = signToken("admin", List.of("ADMIN"), "access",
                "http://localhost:9001", List.of("faculte-api"), Instant.now().plusSeconds(600), Instant.now().plusSeconds(300), signingKey);
        String wrongIssuerToken = signToken("admin", List.of("ADMIN"), "access",
                "http://localhost:8080", List.of("faculte-api"), Instant.now().plusSeconds(600), null, signingKey);
        String wrongAudienceToken = signToken("admin", List.of("ADMIN"), "access",
                "http://localhost:9001", List.of("autre-api"), Instant.now().plusSeconds(600), null, signingKey);
        String wrongSignatureToken = signToken("admin", List.of("ADMIN"), "access",
                "http://localhost:9001", List.of("faculte-api"), Instant.now().plusSeconds(600), null, otherKey);
        String validToken = signToken("admin", List.of("ADMIN"), "access",
                "http://localhost:9001", List.of("faculte-api"), Instant.now().plusSeconds(600), null, signingKey);
        String tamperedToken = validToken.substring(0, validToken.length() - 4) + "abcd";

        for (String badToken : List.of(
                refreshToken, expiredToken, noExpToken, futureNbfToken,
                wrongIssuerToken, wrongAudienceToken, wrongSignatureToken, tamperedToken)) {
            mockMvc.perform(get("/api/etudiants")
                            .header("Authorization", "Bearer " + badToken))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void swaggerEndpointsShouldBeAccessibleWithoutAuthentication() throws Exception {
        MvcResult apiDocs = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(apiDocs.getResponse().getContentAsString()).contains("/api/etudiants");

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    private static String signToken(
            String subject,
            List<String> roles,
            String type,
            String issuer,
            List<String> audience,
            Instant expiresAt,
            Instant notBefore,
            RSAPrivateKey privateKey) throws Exception {
        Instant now = Instant.now();
        JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject(subject)
                .issueTime(Date.from(now))
                .jwtID(UUID.randomUUID().toString());
        if (audience != null) {
            builder.audience(audience);
        }
        if (expiresAt != null) {
            builder.expirationTime(Date.from(expiresAt));
        }
        if (notBefore != null) {
            builder.notBeforeTime(Date.from(notBefore));
        }
        if (roles != null) {
            builder.claim("roles", roles);
        }
        if (type != null) {
            builder.claim("type", type);
        }
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("faculte-key-1").build(),
                builder.build()
        );
        jwt.sign(new RSASSASigner(privateKey));
        return jwt.serialize();
    }
}
