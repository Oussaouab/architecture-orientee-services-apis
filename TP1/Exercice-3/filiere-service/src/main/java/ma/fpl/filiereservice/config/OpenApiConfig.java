package ma.fpl.filiereservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration OpenAPI / Swagger pour filiere-service.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI filiereOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Microservice Filière — TP1 Exercice 3")
                        .version("1.0.0")
                        .description("Microservice responsable de la gestion CRUD des filières universitaires (base dédiée db_filieres)."));
    }
}
