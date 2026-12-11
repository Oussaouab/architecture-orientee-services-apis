package ma.uae.faculte.filiere.configuration;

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
    public OpenAPI filiereOpenApi() {
        String bearerScheme = "BearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("Faculté Filière API")
                        .version("1.0.0")
                        .description("Microservice de gestion des filières et producteur Kafka."))
                .addSecurityItem(new SecurityRequirement().addList(bearerScheme))
                .components(new Components().addSecuritySchemes(bearerScheme, new SecurityScheme()
                        .name(bearerScheme)
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
    }
}
