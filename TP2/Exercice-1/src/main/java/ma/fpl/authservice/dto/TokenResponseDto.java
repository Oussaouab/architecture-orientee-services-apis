package ma.fpl.authservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Réponse d'authentification et de renouvellement conforme aux noms exigés par l'énoncé.
 */
@Schema(name = "TokenResponseDto", description = "Paire de jetons JWT retournée après authentification ou renouvellement")
public class TokenResponseDto {

    @JsonProperty("Access_Token")
    @Schema(name = "Access_Token", description = "Jeton d'accès JWT signé RS256 (durée 15 min)")
    private final String accessToken;

    @JsonProperty("Refresh_Token")
    @Schema(name = "Refresh_Token", description = "Jeton de rafraîchissement JWT signé RS256 (durée 7 jours)")
    private final String refreshToken;

    @JsonProperty("token_type")
    @Schema(name = "token_type", description = "Type du jeton", example = "Bearer")
    private final String tokenType;

    public TokenResponseDto(String accessToken, String refreshToken, String tokenType) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.tokenType = tokenType;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public String getTokenType() {
        return tokenType;
    }
}
