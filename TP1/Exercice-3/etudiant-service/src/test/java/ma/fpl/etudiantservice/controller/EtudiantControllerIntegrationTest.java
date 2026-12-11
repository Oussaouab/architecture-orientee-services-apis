package ma.fpl.etudiantservice.controller;

import ma.fpl.etudiantservice.clients.FiliereClient;
import ma.fpl.etudiantservice.dto.FiliereDto;
import ma.fpl.etudiantservice.exception.FiliereReferenceeIntrouvableException;
import ma.fpl.etudiantservice.exception.ReponseDistanteInvalideException;
import ma.fpl.etudiantservice.exception.ServiceFiliereIndisponibleException;
import ma.fpl.etudiantservice.repository.EtudiantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class EtudiantControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EtudiantRepository etudiantRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private FiliereClient filiereClient;

    @BeforeEach
    void clean() {
        etudiantRepository.deleteAll();
    }

    @Test
    void crudEtudiantEtEnrichissementEtPropagationEtErreurs() throws Exception {
        when(filiereClient.getFiliere(1L))
                .thenReturn(new FiliereDto(1L, "DCC", "DevOps et Cloud Computing"));

        MvcResult createRes = mockMvc.perform(post("/api/etudiants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom": "EL AMRANI", "prenom": "Ali", "cne": "P123456789", "filiereId": 1}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nom").value("EL AMRANI"))
                .andExpect(jsonPath("$.filiere.id").value(1))
                .andExpect(jsonPath("$.filiere.code").value("DCC"))
                .andReturn();

        long id = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asLong();

        // Doublon CNE -> 409
        mockMvc.perform(post("/api/etudiants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom": "AUTRE", "prenom": "Sara", "cne": "p123456789", "filiereId": 1}
                                """))
                .andExpect(status().isConflict());

        // Consultation enrichie et propagation d'une modification de libellé
        when(filiereClient.getFiliere(1L))
                .thenReturn(new FiliereDto(1L, "DCC", "Master DevOps & Cloud Computing"));

        mockMvc.perform(get("/api/etudiants/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filiere.libelle").value("Master DevOps & Cloud Computing"));

        mockMvc.perform(get("/api/etudiants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].filiere.code").value("DCC"));

        // Modification étudiant
        mockMvc.perform(put("/api/etudiants/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom": "EL AMRANI", "prenom": "Ali Yassine", "cne": "P123456789", "filiereId": 1}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prenom").value("Ali Yassine"));

        // Filière supprimée pendant que l'étudiant la référence -> 409 lors de la consultation
        doThrow(new FiliereReferenceeIntrouvableException("Filière supprimée : 1"))
                .when(filiereClient).getFiliere(1L);
        mockMvc.perform(get("/api/etudiants/{id}", id))
                .andExpect(status().isConflict());

        // Service Filière indisponible -> 503
        doThrow(new ServiceFiliereIndisponibleException("Service indisponible", new IOException("refused")))
                .when(filiereClient).getFiliere(1L);
        mockMvc.perform(get("/api/etudiants/{id}", id))
                .andExpect(status().isServiceUnavailable());

        // Réponse distante invalide -> 502
        doThrow(new ReponseDistanteInvalideException("Réponse invalide"))
                .when(filiereClient).getFiliere(1L);
        mockMvc.perform(get("/api/etudiants/{id}", id))
                .andExpect(status().isBadGateway());

        // Suppression -> 204 puis 404
        mockMvc.perform(delete("/api/etudiants/{id}", id))
                .andExpect(status().isNoContent());
        assertFalse(etudiantRepository.existsById(id));
        mockMvc.perform(get("/api/etudiants/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void inscriptionFiliereInexistanteEtValidation_retournent409Et400() throws Exception {
        when(filiereClient.getFiliere(999L))
                .thenThrow(new FiliereReferenceeIntrouvableException("Filière introuvable : 999"));

        mockMvc.perform(post("/api/etudiants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom": "BENALI", "prenom": "Omar", "cne": "K99887766", "filiereId": 999}
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/etudiants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom": "", "prenom": "", "cne": "", "filiereId": null}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void openApiEtSwagger_sontDisponibles() throws Exception {
        MvcResult docs = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(docs.getResponse().getContentAsString().contains("/api/etudiants"));

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
