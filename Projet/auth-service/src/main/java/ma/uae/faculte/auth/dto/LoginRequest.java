package ma.uae.faculte.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * Requête JSON d'authentification.
 */
public record LoginRequest(
        @Schema(description = "Nom d'utilisateur", example = "admin")
        @NotBlank(message = "Le nom d'utilisateur est obligatoire.")
        String username,

        @Schema(description = "Mot de passe", example = "admin123")
        @NotBlank(message = "Le mot de passe est obligatoire.")
        String password
) {
}
