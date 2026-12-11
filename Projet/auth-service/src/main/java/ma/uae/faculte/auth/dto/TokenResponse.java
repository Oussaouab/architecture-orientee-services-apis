package ma.uae.faculte.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Réponse OAuth2 / JWT retournée lors d'une connexion ou d'un renouvellement réussi.
 */
public record TokenResponse(
        @Schema(description = "Type de jeton", example = "Bearer")
        String tokenType,

        @Schema(description = "Jeton d'accès JWT signé RS256")
        String accessToken,

        @Schema(description = "Jeton de rafraîchissement JWT signé RS256")
        String refreshToken,

        @Schema(description = "Durée de validité de l'Access Token en secondes", example = "900")
        long expiresIn
) {
}
