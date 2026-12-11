package ma.fpl.etudiantservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration OpenAPI / Swagger pour etudiant-service.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI etudiantOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Microservice Étudiant — TP1 Exercice 3")
                        .version("1.0.0")
                        .description("Microservice responsable de la gestion des étudiants (base dédiée db_etudiants) et enrichissement synchrone via filiere-service."));
    }
}
