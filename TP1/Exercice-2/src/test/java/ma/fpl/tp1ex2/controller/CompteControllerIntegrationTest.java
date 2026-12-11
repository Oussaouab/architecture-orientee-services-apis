package ma.fpl.tp1ex2.controller;

import ma.fpl.tp1ex2.entities.Compte;
import ma.fpl.tp1ex2.repository.CompteRepository;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CompteControllerIntegrationTest {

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

    @Test
    void scenarioCompletCrudCreditDebitSoldeEtPersistanceH2() throws Exception {
        String createPayload = """
                {
                  "nom": "Karim Tazi",
                  "tel": "0612345678",
                  "solde": 1000.00
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/comptes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nom").value("Karim Tazi"))
                .andExpect(jsonPath("$.tel").value("0612345678"))
                .andExpect(jsonPath("$.solde").value(Matchers.comparesEqualTo(1000.00)))
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long id = createdJson.get("id").asLong();

        // Persistance effective en base H2
        Compte enBase = compteRepository.findById(id).orElseThrow();
        assertEquals("0612345678", enBase.getTel());
        assertEquals(0, new BigDecimal("1000.00").compareTo(enBase.getSolde()));

        // Consultation par ID et liste
        mockMvc.perform(get("/api/comptes/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));

        mockMvc.perform(get("/api/comptes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Crédit 500 -> 1500
        mockMvc.perform(put("/api/comptes/{id}/credit", id).param("montant", "500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solde").value(Matchers.comparesEqualTo(1500.00)));

        // Débit 300 -> 1200
        mockMvc.perform(put("/api/comptes/{id}/debit", id).param("montant", "300"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solde").value(Matchers.comparesEqualTo(1200.00)));

        // Consultation du solde
        MvcResult soldeResult = mockMvc.perform(get("/api/comptes/{id}/solde", id))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(0, new BigDecimal("1200.00").compareTo(new BigDecimal(soldeResult.getResponse().getContentAsString())));

        // Débit supérieur au solde (2000) -> 409 et solde conservé à 1200
        mockMvc.perform(put("/api/comptes/{id}/debit", id).param("montant", "2000"))
                .andExpect(status().isConflict());

        assertEquals(0, new BigDecimal("1200.00").compareTo(compteRepository.findById(id).orElseThrow().getSolde()));

        // Montant négatif / nul -> 400 et solde conservé à 1200
        mockMvc.perform(put("/api/comptes/{id}/credit", id).param("montant", "-50"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/comptes/{id}/debit", id).param("montant", "0"))
                .andExpect(status().isBadRequest());

        assertEquals(0, new BigDecimal("1200.00").compareTo(compteRepository.findById(id).orElseThrow().getSolde()));

        // Modification du compte
        String updatePayload = """
                {
                  "nom": "Karim Tazi Modifié",
                  "tel": "0699887766",
                  "solde": 1250.50
                }
                """;
        mockMvc.perform(put("/api/comptes/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Karim Tazi Modifié"))
                .andExpect(jsonPath("$.solde").value(Matchers.comparesEqualTo(1250.50)));

        // Débit égal au solde disponible -> 0.00
        mockMvc.perform(put("/api/comptes/{id}/debit", id).param("montant", "1250.50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solde").value(Matchers.comparesEqualTo(0.00)));

        // Suppression -> 204 puis 404
        mockMvc.perform(delete("/api/comptes/{id}", id))
                .andExpect(status().isNoContent());

        assertFalse(compteRepository.existsById(id));

        mockMvc.perform(get("/api/comptes/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void validationEtCasErreur_retournentCodesHttpAttendus() throws Exception {
        // Solde initial négatif -> 400
        mockMvc.perform(post("/api/comptes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom": "Test", "tel": "0612345678", "solde": -100}
                                """))
                .andExpect(status().isBadRequest());

        // Données obligatoires manquantes -> 400
        mockMvc.perform(post("/api/comptes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom": "", "tel": "", "solde": null}
                                """))
                .andExpect(status().isBadRequest());

        // Compte inexistant -> 404
        mockMvc.perform(get("/api/comptes/9999")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/comptes/9999/solde")).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/comptes/9999")).andExpect(status().isNotFound());
    }

    @Test
    void openApiEtSwaggerUi_sontAccessibles() throws Exception {
        MvcResult apiDocs = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn();
        String json = apiDocs.getResponse().getContentAsString();
        assertTrue(json.contains("/api/comptes"));
        assertTrue(json.contains("Comptes bancaires"));

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
