package ma.fpl.authservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * Requête de renouvellement d'Access Token pour POST /RefreToken.
 */
@Schema(name = "RefreshTokenRequestDto", description = "Requête contenant le Refresh Token valide")
public class RefreshTokenRequestDto {

    @NotBlank(message = "Le champ Refresh_Token est obligatoire.")
    @JsonProperty("Refresh_Token")
    @Schema(name = "Refresh_Token", description = "Jeton de rafraîchissement JWT RS256", example = "eyJhbGciOiJSUzI1NiJ9...", requiredMode = Schema.RequiredMode.REQUIRED)
    private String refreshToken;

    public RefreshTokenRequestDto() {
    }

    public RefreshTokenRequestDto(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
