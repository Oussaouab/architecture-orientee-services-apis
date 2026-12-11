package ma.fpl.banquesecured.configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration OpenAPI / Swagger avec schéma Bearer JWT (bearerAuth).
 */
@Configuration
public class OpenApiConfig {

    public static final String BEARER_SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI banqueSecuredOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Gestion des Comptes Bancaires Sécurisée — TP2 Exercice 2")
                        .version("1.0.0")
                        .description("Microservice RESTful bancaire protégé par OAuth2 Resource Server et jetons JWT RS256 émis par auth-service (base H2 dédiée)."))
                .components(new Components()
                        .addSecuritySchemes(BEARER_SCHEME_NAME, new SecurityScheme()
                                .name(BEARER_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Saisir un Access Token JWT valide obtenu auprès de auth-service (POST /Login).")));
    }
}
