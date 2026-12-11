package ma.fpl.tp1ex1.controller;

import ma.fpl.tp1ex1.service.CalculService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CalculateurController.class)
@Import(CalculService.class)
class CalculateurControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void calculerSomme_10Et20_retourneHttp200Et30Point0() throws Exception {
        mockMvc.perform(get("/api/calcul").param("n1", "10").param("n2", "20"))
                .andExpect(status().isOk())
                .andExpect(content().string("30.0"));
    }

    @ParameterizedTest
    @CsvSource({
            "10, 20, 30.0",
            "5.5, 2.3, 7.8",
            "-5, 3, -2.0",
            "-10, -20, -30.0",
            "0, 0, 0.0"
    })
    void calculerSomme_casValides_retourneHttp200EtSomme(String n1, String n2, double expected) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/calcul").param("n1", n1).param("n2", n2))
                .andExpect(status().isOk())
                .andReturn();

        double actual = Double.parseDouble(result.getResponse().getContentAsString());
        assertEquals(expected, actual, 1e-9);
    }

    @Test
    void calculerSomme_n1Absent_retourneHttp400() throws Exception {
        mockMvc.perform(get("/api/calcul").param("n2", "20"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void calculerSomme_n2Absent_retourneHttp400() throws Exception {
        mockMvc.perform(get("/api/calcul").param("n1", "10"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void calculerSomme_parametreNonNumerique_retourneHttp400() throws Exception {
        mockMvc.perform(get("/api/calcul").param("n1", "abc").param("n2", "20"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void calculerSomme_nan_retourneHttp400() throws Exception {
        mockMvc.perform(get("/api/calcul").param("n1", "NaN").param("n2", "20"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void calculerSomme_infinity_retourneHttp400() throws Exception {
        mockMvc.perform(get("/api/calcul").param("n1", "Infinity").param("n2", "20"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void calculerSomme_debordementResultat_retourneHttp400() throws Exception {
        mockMvc.perform(get("/api/calcul").param("n1", "1e308").param("n2", "1e308"))
                .andExpect(status().isBadRequest());
    }
}
