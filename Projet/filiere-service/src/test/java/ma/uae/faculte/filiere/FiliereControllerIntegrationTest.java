package ma.uae.faculte.filiere;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import ma.uae.faculte.filiere.dto.RequestFiliereDto;
import ma.uae.faculte.filiere.dto.ResponseFiliereDto;
import ma.uae.faculte.filiere.repository.FiliereRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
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
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class FiliereControllerIntegrationTest {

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
    private FiliereRepository filiereRepository;

    @MockitoBean
    private KafkaTemplate<String, String> kafkaTemplate;

    @BeforeEach
    void setUp() {
        filiereRepository.deleteAll();
        clearInvocations(kafkaTemplate);
        CompletableFuture<SendResult<String, String>> okFuture = CompletableFuture.completedFuture(null);
        when(kafkaTemplate.send(anyString(), anyString(), anyString())).thenReturn(okFuture);
    }

    @Test
    void fullCrudSecurityAndValidationFlowShouldMatchSpecification() throws Exception {
        String adminToken = signToken("admin", List.of("ADMIN"), "access",
                "http://localhost:9001", List.of("faculte-api"), Instant.now().plusSeconds(600), signingKey);
        String userToken = signToken("user", List.of("USER"), "access",
                "http://localhost:9001", List.of("faculte-api"), Instant.now().plusSeconds(600), signingKey);

        // 1. Anonyme -> 401 JSON
        mockMvc.perform(get("/api/filieres"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
        mockMvc.perform(get("/api/filieres/1"))
                .andExpect(status().isUnauthorized());

        // 2. Création par USER -> 403 JSON, aucune publication Kafka
        mockMvc.perform(post("/api/filieres")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestFiliereDto("MDCC", "Master DevOps"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        verifyNoInteractions(kafkaTemplate);

        // 3. Création par ADMIN -> 201 + événement CREATED
        MvcResult createResult = mockMvc.perform(post("/api/filieres")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestFiliereDto("MDCC", "DevOps & Cloud"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.code").value("MDCC"))
                .andExpect(jsonPath("$.libelle").value("DevOps & Cloud"))
                .andReturn();
        ResponseFiliereDto created = objectMapper.readValue(createResult.getResponse().getContentAsString(), ResponseFiliereDto.class);
        verify(kafkaTemplate, times(1)).send(
                org.mockito.ArgumentMatchers.eq("faculte.filieres.v1"),
                org.mockito.ArgumentMatchers.eq(String.valueOf(created.id())),
                org.mockito.ArgumentMatchers.contains("\"type\":\"CREATED\"")
        );

        // 4. Consultation par USER et ADMIN -> 200 (sans événement Kafka)
        clearInvocations(kafkaTemplate);
        mockMvc.perform(get("/api/filieres/" + created.id())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("MDCC"));
        mockMvc.perform(get("/api/filieres/" + created.id())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.libelle").value("DevOps & Cloud"));
        verifyNoInteractions(kafkaTemplate);

        // 5. Liste par ADMIN -> 200 ; par USER -> 403
        mockMvc.perform(get("/api/filieres")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("MDCC"));
        mockMvc.perform(get("/api/filieres")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        // 6. Code dupliqué -> 409 ; données invalides -> 400
        mockMvc.perform(post("/api/filieres")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestFiliereDto("mdcc", "Doublon"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
        mockMvc.perform(post("/api/filieres")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"\",\"libelle\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(kafkaTemplate);

        // 7. Modification par USER -> 403 ; par ADMIN -> 200 + événement UPDATED
        mockMvc.perform(put("/api/filieres/" + created.id())
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestFiliereDto("MDCC", "Refusé"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(kafkaTemplate);

        mockMvc.perform(put("/api/filieres/" + created.id())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestFiliereDto("MDCC", "Cloud & DevOps"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.libelle").value("Cloud & DevOps"));
        verify(kafkaTemplate, times(1)).send(
                org.mockito.ArgumentMatchers.eq("faculte.filieres.v1"),
                org.mockito.ArgumentMatchers.eq(String.valueOf(created.id())),
                org.mockito.ArgumentMatchers.contains("\"type\":\"UPDATED\"")
        );

        // 8. Filière inexistante -> 404 (GET, PUT, DELETE) et id invalide -> 400
        mockMvc.perform(get("/api/filieres/99999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mockMvc.perform(put("/api/filieres/99999")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestFiliereDto("MDCC", "Inexistant"))))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/filieres/99999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/filieres/abc")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        mockMvc.perform(post("/api/filieres")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // 9. Suppression par USER -> 403 ; par ADMIN -> 204 + événement DELETED
        clearInvocations(kafkaTemplate);
        mockMvc.perform(delete("/api/filieres/" + created.id())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
        verifyNoInteractions(kafkaTemplate);

        mockMvc.perform(delete("/api/filieres/" + created.id())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
        verify(kafkaTemplate, times(1)).send(
                org.mockito.ArgumentMatchers.eq("faculte.filieres.v1"),
                org.mockito.ArgumentMatchers.eq(String.valueOf(created.id())),
                org.mockito.ArgumentMatchers.contains("\"type\":\"DELETED\"")
        );

        // 10. Consultation après suppression -> 404
        mockMvc.perform(get("/api/filieres/" + created.id())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidTokensRefreshTokensAndTp2StyleTokensMustBeRejectedWith401() throws Exception {
        String refreshToken = signToken("admin", null, "refresh",
                "http://localhost:9001", null, Instant.now().plusSeconds(3600), signingKey);
        String expiredToken = signToken("admin", List.of("ADMIN"), "access",
                "http://localhost:9001", List.of("faculte-api"), Instant.now().minusSeconds(120), signingKey);
        String noExpToken = signToken("admin", List.of("ADMIN"), "access",
                "http://localhost:9001", List.of("faculte-api"), null, signingKey);
        String wrongIssuerToken = signToken("admin", List.of("ADMIN"), "access",
                "http://localhost:8080", List.of("faculte-api"), Instant.now().plusSeconds(600), signingKey);
        String wrongAudienceToken = signToken("admin", List.of("ADMIN"), "access",
                "http://localhost:9001", List.of("tp2-api"), Instant.now().plusSeconds(600), signingKey);
        String wrongSignatureToken = signToken("admin", List.of("ADMIN"), "access",
                "http://localhost:9001", List.of("faculte-api"), Instant.now().plusSeconds(600), otherKey);
        String validToken = signToken("admin", List.of("ADMIN"), "access",
                "http://localhost:9001", List.of("faculte-api"), Instant.now().plusSeconds(600), signingKey);
        String tamperedToken = validToken.substring(0, validToken.length() - 4) + "abcd";

        for (String badToken : List.of(
                refreshToken, expiredToken, noExpToken, wrongIssuerToken, wrongAudienceToken, wrongSignatureToken, tamperedToken)) {
            mockMvc.perform(get("/api/filieres")
                            .header("Authorization", "Bearer " + badToken))
                    .andExpect(status().isUnauthorized());
        }
        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    void swaggerEndpointsShouldBeAccessibleWithoutAuthentication() throws Exception {
        MvcResult apiDocs = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(apiDocs.getResponse().getContentAsString()).contains("/api/filieres");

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
