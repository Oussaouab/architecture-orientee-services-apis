package ma.fpl.authservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * Requête d'authentification pour POST /Login.
 */
@Schema(name = "LoginRequestDto", description = "Identifiants utilisateur pour l'authentification")
public class LoginRequestDto {

    @NotBlank(message = "Le nom d'utilisateur est obligatoire.")
    @Schema(description = "Nom d'utilisateur", example = "admin", requiredMode = Schema.RequiredMode.REQUIRED)
    private String username;

    @NotBlank(message = "Le mot de passe est obligatoire.")
    @Schema(description = "Mot de passe utilisateur", example = "admin123", requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;

    public LoginRequestDto() {
    }

    public LoginRequestDto(String username, String password) {
        this.username = username;
        this.password = password;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
