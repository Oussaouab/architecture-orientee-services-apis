package ma.fpl.banquesecured.controller;

import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import ma.fpl.banquesecured.entities.Compte;
import ma.fpl.banquesecured.repository.CompteRepository;
import ma.fpl.banquesecured.support.TestRsaKeys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests d'intégration bout-en-bout avec de véritables en-têtes Authorization: Bearer
 * signés RS256 par une paire RSA temporaire de test.
 */
@SpringBootTest
@AutoConfigureMockMvc
class JwtSecurityEndToEndMockMvcTest {

    @TempDir
    static Path tempDir;

    private static KeyPair testKeyPair;
    private static JwtEncoder testJwtEncoder;

    @DynamicPropertySource
    static void registerTestKey(DynamicPropertyRegistry registry) {
        testKeyPair = TestRsaKeys.generateTemporaryKeyPair();
        Path pub = TestRsaKeys.writePublicKeyPem(tempDir.resolve("publicKey.pem"), testKeyPair);
        registry.add("rsa.public-key-path", () -> pub.toAbsolutePath().toString());
        JWK jwk = new RSAKey.Builder((RSAPublicKey) testKeyPair.getPublic())
                .privateKey((RSAPrivateKey) testKeyPair.getPrivate())
                .build();
        testJwtEncoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwk)));
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CompteRepository compteRepository;

    private Long compteId;

    @BeforeEach
    void setupCompte() {
        compteRepository.deleteAll();
        compteId = compteRepository.save(new Compte(null, "Titulaire Test", "0612345678", new BigDecimal("1000.00"))).getId();
    }

    @Test
    void veritablesBearerJwt_rejets401Et403EtConservationSolde() throws Exception {
        String adminAccess = mintJwt("admin", List.of("ADMIN"), "access", Instant.now().plusSeconds(600));
        String userAccess = mintJwt("user", List.of("USER"), "access", Instant.now().plusSeconds(600));
        String refreshJwt = mintJwt("admin", null, "refresh", Instant.now().plusSeconds(3600));
        String expiredJwt = mintJwt("admin", List.of("ADMIN"), "access", Instant.now().minusSeconds(60));
        String tamperedJwt = adminAccess.substring(0, adminAccess.length() - 4) + "AAAA";

        // 401 : anonyme, invalide, falsifié, expiré, Refresh Token
        mockMvc.perform(get("/api/comptes/{id}", compteId)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/comptes/{id}", compteId).header("Authorization", "Bearer invalid.jwt"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/comptes/{id}", compteId).header("Authorization", "Bearer " + tamperedJwt))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/comptes/{id}", compteId).header("Authorization", "Bearer " + expiredJwt))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/comptes/{id}", compteId).header("Authorization", "Bearer " + refreshJwt))
                .andExpect(status().isUnauthorized());

        // 403 : USER interdit sur POST/GET-all/PUT-update/DELETE, solde intact
        mockMvc.perform(post("/api/comptes")
                        .header("Authorization", "Bearer " + userAccess)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom": "Interdit", "tel": "0611223344", "solde": 500.00}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/comptes/{id}/credit", compteId)
                        .header("Authorization", "Bearer " + expiredJwt)
                        .param("montant", "500"))
                .andExpect(status().isUnauthorized());
        assertEquals(0, new BigDecimal("1000.00").compareTo(compteRepository.findById(compteId).orElseThrow().getSolde()));

        // 200 : USER autorisé à créditer, ADMIN autorisé à lister
        mockMvc.perform(put("/api/comptes/{id}/credit", compteId)
                        .header("Authorization", "Bearer " + userAccess)
                        .param("montant", "250"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solde").value(1250.00));

        mockMvc.perform(get("/api/comptes").header("Authorization", "Bearer " + adminAccess))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    private String mintJwt(String subject, List<String> roles, String tokenType, Instant exp) {
        JwtClaimsSet.Builder b = JwtClaimsSet.builder()
                .id(UUID.randomUUID().toString())
                .issuer("http://localhost:9001")
                .subject(subject)
                .issuedAt(Instant.now().minusSeconds(120))
                .expiresAt(exp)
                .claim("token_type", tokenType);
        if ("access".equals(tokenType)) {
            b.audience(List.of("tp2-banque-api"));
        }
        if (roles != null) {
            b.claim("roles", roles);
        }
        return testJwtEncoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).build(), b.build())
        ).getTokenValue();
    }
}
