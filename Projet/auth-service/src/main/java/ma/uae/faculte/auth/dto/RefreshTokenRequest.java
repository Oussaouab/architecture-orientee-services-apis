package ma.uae.faculte.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * Requête JSON de renouvellement des jetons via un Refresh Token.
 */
public record RefreshTokenRequest(
        @Schema(description = "Refresh Token JWT valide")
        @NotBlank(message = "Le refreshToken est obligatoire.")
        String refreshToken
) {
}
