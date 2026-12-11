package ma.fpl.tp1ex2.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration OpenAPI / Swagger pour la documentation de l'API de gestion des comptes.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI tp1Ex2OpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Gestion des Comptes Bancaires — TP1 Exercice 2")
                        .version("1.0.0")
                        .description("Microservice RESTful permettant la gestion CRUD des comptes bancaires ainsi que les opérations de crédit, débit et consultation de solde (base H2 en mémoire)."));
    }
}
