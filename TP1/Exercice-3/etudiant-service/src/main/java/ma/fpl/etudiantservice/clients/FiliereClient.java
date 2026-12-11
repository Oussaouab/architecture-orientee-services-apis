package ma.fpl.etudiantservice.clients;

import ma.fpl.etudiantservice.dto.FiliereDto;
import ma.fpl.etudiantservice.exception.FiliereReferenceeIntrouvableException;
import ma.fpl.etudiantservice.exception.ReponseDistanteInvalideException;
import ma.fpl.etudiantservice.exception.ServiceFiliereIndisponibleException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Client HTTP synchrone interrogeant le microservice filiere-service via {@link RestClient}.
 */
@Component
public class FiliereClient {

    private final RestClient restClient;

    public FiliereClient(RestClient filiereRestClient) {
        this.restClient = filiereRestClient;
    }

    /**
     * Récupère une filière par son identifiant auprès de filiere-service.
     *
     * @param id identifiant de la filière
     * @return données validées de la filière
     */
    public FiliereDto getFiliere(Long id) {
        try {
            FiliereDto filiere = restClient
                    .get()
                    .uri("/api/filieres/{id}", id)
                    .retrieve()
                    .body(FiliereDto.class);

            if (filiere == null || filiere.getId() == null || isBlank(filiere.getCode()) || isBlank(filiere.getLibelle())) {
                throw new ReponseDistanteInvalideException(
                        "Réponse invalide ou incomplète reçue de filiere-service pour la filière : " + id);
            }
            return filiere;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new FiliereReferenceeIntrouvableException(
                    "Filière introuvable dans filiere-service pour l'identifiant : " + id);
        } catch (ResourceAccessException ex) {
            throw new ServiceFiliereIndisponibleException(
                    "Le service filiere-service est inaccessible.", ex);
        } catch (RestClientResponseException ex) {
            throw new ReponseDistanteInvalideException(
                    "Réponse d'erreur HTTP " + ex.getStatusCode().value() + " reçue de filiere-service.", ex);
        } catch (RestClientException ex) {
            throw new ReponseDistanteInvalideException(
                    "Impossible d'interpréter la réponse de filiere-service.", ex);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
