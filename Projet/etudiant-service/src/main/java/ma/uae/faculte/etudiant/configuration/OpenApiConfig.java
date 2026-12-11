package ma.uae.faculte.etudiant.configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Paramétrage Swagger / OpenAPI 3 avec authentification Bearer JWT.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI etudiantOpenApi() {
        String bearerScheme = "BearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("Faculté Étudiant API")
                        .version("1.0.0")
                        .description("Microservice de gestion des étudiants et projection locale Kafka des filières."))
                .addSecurityItem(new SecurityRequirement().addList(bearerScheme))
                .components(new Components().addSecuritySchemes(bearerScheme, new SecurityScheme()
                        .name(bearerScheme)
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
    }
}
