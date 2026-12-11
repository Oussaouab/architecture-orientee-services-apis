package ma.uae.faculte.auth.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration OpenAPI / Swagger UI pour le service d'authentification.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI authOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Faculté Auth Service API")
                        .version("1.0.0")
                        .description("Service d'authentification JWT RS256 et publication de clés publiques JWKS.")
                        .contact(new Contact().name("Master DevOps & Cloud Computing - FPL")));
    }
}
