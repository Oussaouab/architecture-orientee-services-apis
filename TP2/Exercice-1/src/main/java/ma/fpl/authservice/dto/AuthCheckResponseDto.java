package ma.fpl.authservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Réponse non sensible retournée par les endpoints pédagogiques de vérification.
 */
@Schema(name = "AuthCheckResponseDto", description = "Informations non sensibles sur l'identité authentifiée")
public class AuthCheckResponseDto {

    private final String username;
    private final List<String> roles;
    private final String message;

    public AuthCheckResponseDto(String username, List<String> roles, String message) {
        this.username = username;
        this.roles = roles;
        this.message = message;
    }

    public String getUsername() {
        return username;
    }

    public List<String> getRoles() {
        return roles;
    }

    public String getMessage() {
        return message;
    }
}
