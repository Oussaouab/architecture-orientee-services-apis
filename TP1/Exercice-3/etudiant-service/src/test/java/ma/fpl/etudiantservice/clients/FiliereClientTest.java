package ma.fpl.etudiantservice.clients;

import ma.fpl.etudiantservice.dto.FiliereDto;
import ma.fpl.etudiantservice.exception.FiliereReferenceeIntrouvableException;
import ma.fpl.etudiantservice.exception.ReponseDistanteInvalideException;
import ma.fpl.etudiantservice.exception.ServiceFiliereIndisponibleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class FiliereClientTest {

    private MockRestServiceServer mockServer;
    private FiliereClient filiereClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://localhost:8081");
        mockServer = MockRestServiceServer.bindTo(builder).build();
        filiereClient = new FiliereClient(builder.build());
    }

    @Test
    void getFiliere_reponseValide_retourneFiliereDto() {
        mockServer.expect(requestTo("http://localhost:8081/api/filieres/1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"id": 1, "code": "DCC", "libelle": "DevOps et Cloud Computing"}
                        """, MediaType.APPLICATION_JSON));

        FiliereDto dto = filiereClient.getFiliere(1L);
        assertEquals(1L, dto.getId());
        assertEquals("DCC", dto.getCode());
        assertEquals("DevOps et Cloud Computing", dto.getLibelle());
        mockServer.verify();
    }

    @Test
    void getFiliere_http404_leveFiliereReferenceeIntrouvableException() {
        mockServer.expect(requestTo("http://localhost:8081/api/filieres/99"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThrows(FiliereReferenceeIntrouvableException.class, () -> filiereClient.getFiliere(99L));
        mockServer.verify();
    }

    @Test
    void getFiliere_http500_leveReponseDistanteInvalideException() {
        mockServer.expect(requestTo("http://localhost:8081/api/filieres/1"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThrows(ReponseDistanteInvalideException.class, () -> filiereClient.getFiliere(1L));
        mockServer.verify();
    }

    @Test
    void getFiliere_corpsIncompletOuVide_leveReponseDistanteInvalideException() {
        mockServer.expect(requestTo("http://localhost:8081/api/filieres/1"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        assertThrows(ReponseDistanteInvalideException.class, () -> filiereClient.getFiliere(1L));
        mockServer.verify();
    }

    @Test
    void getFiliere_serviceInaccessible_leveServiceFiliereIndisponibleException() {
        ClientHttpRequestFactory failingFactory = (uri, httpMethod) -> {
            throw new ResourceAccessException("Connection refused", new IOException("Connection refused"));
        };
        RestClient failingClient = RestClient.builder()
                .baseUrl("http://localhost:8081")
                .requestFactory(failingFactory)
                .build();
        FiliereClient client = new FiliereClient(failingClient);

        assertThrows(ServiceFiliereIndisponibleException.class, () -> client.getFiliere(1L));
    }
}
