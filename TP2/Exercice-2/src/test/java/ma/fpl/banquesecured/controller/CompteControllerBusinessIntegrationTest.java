package ma.fpl.banquesecured.controller;

import ma.fpl.banquesecured.entities.Compte;
import ma.fpl.banquesecured.repository.CompteRepository;
import ma.fpl.banquesecured.support.TestRsaKeys;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.security.KeyPair;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests d'intégration métier et RBAC utilisant des JwtAuthenticationToken simulés
 * (SecurityMockMvcRequestPostProcessors.jwt) sur une base H2 isolée.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CompteControllerBusinessIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerTestKey(DynamicPropertyRegistry registry) {
        KeyPair kp = TestRsaKeys.generateTemporaryKeyPair();
        Path pub = TestRsaKeys.writePublicKeyPem(tempDir.resolve("publicKey.pem"), kp);
        registry.add("rsa.public-key-path", () -> pub.toAbsolutePath().toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CompteRepository compteRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void cleanDb() {
        compteRepository.deleteAll();
    }

    private SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor adminJwt() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor userJwt() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }

    @Test
    void scenarioCompletBancaireEtMatriceRbacEtPersistanceH2() throws Exception {
        // Accès anonyme refusé -> 401
        mockMvc.perform(get("/api/comptes")).andExpect(status().isUnauthorized());

        // Création réservée ADMIN : USER refusé (403), ADMIN accepté (201)
        String createPayload = """
                {"nom": "Karim Tazi", "tel": "0612345678", "solde": 1000.00}
                """;
        mockMvc.perform(post("/api/comptes").with(userJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isForbidden());

        MvcResult createResult = mockMvc.perform(post("/api/comptes").with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tel").value("0612345678"))
                .andExpect(jsonPath("$.solde").value(Matchers.comparesEqualTo(1000.00)))
                .andReturn();

        long id = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();
        Compte enBase = compteRepository.findById(id).orElseThrow();
        assertEquals(0, new BigDecimal("1000.00").compareTo(enBase.getSolde()));

        // Consultation par ID : ADMIN (200) et USER (200)
        mockMvc.perform(get("/api/comptes/{id}", id).with(adminJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));
        mockMvc.perform(get("/api/comptes/{id}", id).with(userJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));

        // Liste : ADMIN (200), USER (403)
        mockMvc.perform(get("/api/comptes").with(adminJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/comptes").with(userJwt()))
                .andExpect(status().isForbidden());

        // Modification & suppression interdites à USER (403), solde conservé
        mockMvc.perform(put("/api/comptes/{id}", id).with(userJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom": "Pirate", "tel": "0600000000", "solde": 999999.00}
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/comptes/{id}", id).with(userJwt()))
                .andExpect(status().isForbidden());
        assertEquals(0, new BigDecimal("1000.00").compareTo(compteRepository.findById(id).orElseThrow().getSolde()));

        // Crédit 500 par USER -> 1500
        mockMvc.perform(put("/api/comptes/{id}/credit", id).with(userJwt()).param("montant", "500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solde").value(Matchers.comparesEqualTo(1500.00)));

        // Débit 300 par USER -> 1200
        mockMvc.perform(put("/api/comptes/{id}/debit", id).with(userJwt()).param("montant", "300"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solde").value(Matchers.comparesEqualTo(1200.00)));

        // Solde par USER & ADMIN -> 1200
        MvcResult soldeUser = mockMvc.perform(get("/api/comptes/{id}/solde", id).with(userJwt()))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(0, new BigDecimal("1200.00").compareTo(new BigDecimal(soldeUser.getResponse().getContentAsString())));
        mockMvc.perform(get("/api/comptes/{id}/solde", id).with(adminJwt())).andExpect(status().isOk());

        // Débit supérieur au solde (2000) -> 409 et solde conservé
        mockMvc.perform(put("/api/comptes/{id}/debit", id).with(userJwt()).param("montant", "2000"))
                .andExpect(status().isConflict());
        assertEquals(0, new BigDecimal("1200.00").compareTo(compteRepository.findById(id).orElseThrow().getSolde()));

        // Montants négatifs / nuls -> 400 et solde conservé
        mockMvc.perform(put("/api/comptes/{id}/credit", id).with(adminJwt()).param("montant", "-50"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/comptes/{id}/debit", id).with(userJwt()).param("montant", "0"))
                .andExpect(status().isBadRequest());
        assertEquals(0, new BigDecimal("1200.00").compareTo(compteRepository.findById(id).orElseThrow().getSolde()));

        // Modification par ADMIN -> 200
        mockMvc.perform(put("/api/comptes/{id}", id).with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom": "Karim Tazi Modifié", "tel": "0699887766", "solde": 1250.50}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solde").value(Matchers.comparesEqualTo(1250.50)));

        // Débit égal au solde disponible par ADMIN -> 0.00
        mockMvc.perform(put("/api/comptes/{id}/debit", id).with(adminJwt()).param("montant", "1250.50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solde").value(Matchers.comparesEqualTo(0.00)));

        // Suppression par ADMIN -> 204 puis 404
        mockMvc.perform(delete("/api/comptes/{id}", id).with(adminJwt()))
                .andExpect(status().isNoContent());
        assertFalse(compteRepository.existsById(id));
        mockMvc.perform(get("/api/comptes/{id}", id).with(adminJwt()))
                .andExpect(status().isNotFound());
    }

    @Test
    void validationEtInexistants_retournent400Et404() throws Exception {
        mockMvc.perform(post("/api/comptes").with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom": "Test", "tel": "0612345678", "solde": -100}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/comptes").with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom": "", "tel": "", "solde": null}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/comptes/9999").with(adminJwt())).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/comptes/9999/solde").with(userJwt())).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/comptes/9999").with(adminJwt())).andExpect(status().isNotFound());
    }

    @Test
    void swaggerEtOpenApi_publicsAvecBearerAuth() throws Exception {
        MvcResult docs = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn();
        String body = docs.getResponse().getContentAsString();
        assertTrue(body.contains("/api/comptes"));
        assertTrue(body.contains("bearerAuth"));

        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
