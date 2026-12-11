package ma.fpl.filiereservice.controller;

import ma.fpl.filiereservice.repository.FiliereRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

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
class FiliereControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FiliereRepository filiereRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void clean() {
        filiereRepository.deleteAll();
    }

    @Test
    void crudFiliereEtReglesUniciteEtValidation() throws Exception {
        MvcResult createRes = mockMvc.perform(post("/api/filieres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "DCC", "libelle": "DevOps et Cloud Computing"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("DCC"))
                .andReturn();

        long id = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asLong();

        // Doublon de code (insensible à la casse) -> 409
        mockMvc.perform(post("/api/filieres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "dcc", "libelle": "Autre"}
                                """))
                .andExpect(status().isConflict());

        // Validation champs obligatoires -> 400
        mockMvc.perform(post("/api/filieres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "", "libelle": ""}
                                """))
                .andExpect(status().isBadRequest());

        // Consultation et liste
        mockMvc.perform(get("/api/filieres/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.libelle").value("DevOps et Cloud Computing"));

        mockMvc.perform(get("/api/filieres"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Modification
        mockMvc.perform(put("/api/filieres/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "DCC", "libelle": "Master DevOps & Cloud"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.libelle").value("Master DevOps & Cloud"));

        // Suppression -> 204 puis 404
        mockMvc.perform(delete("/api/filieres/{id}", id))
                .andExpect(status().isNoContent());

        assertFalse(filiereRepository.existsById(id));

        mockMvc.perform(get("/api/filieres/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void openApiEtSwagger_sontDisponibles() throws Exception {
        MvcResult docs = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(docs.getResponse().getContentAsString().contains("/api/filieres"));

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
