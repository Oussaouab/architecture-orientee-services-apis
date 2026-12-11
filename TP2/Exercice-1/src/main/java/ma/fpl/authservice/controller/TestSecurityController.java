package ma.fpl.authservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import ma.fpl.authservice.configuration.OpenApiConfig;
import ma.fpl.authservice.dto.AuthCheckResponseDto;
import ma.fpl.authservice.exception.ApiErrorResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoints pédagogiques complémentaires destinés à démontrer le filtrage Bearer JWT et les rôles.
 */
@RestController
@RequestMapping("/api/test")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME_NAME)
@Tag(name = "Vérification pédagogique RBAC", description = "Endpoints protégés complémentaires pour vérifier les codes 200, 401 et 403")
public class TestSecurityController {

    @GetMapping("/authenticated")
    @Operation(summary = "Ressource protégée tout utilisateur authentifié", description = "Nécessite un Access Token valide (rôle ADMIN ou USER).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Accès authentifié autorisé",
                    content = @Content(schema = @Schema(implementation = AuthCheckResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Token absent, invalide ou Refresh Token utilisé",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<AuthCheckResponseDto> authenticated(Authentication authentication) {
        return ResponseEntity.ok(new AuthCheckResponseDto(
                authentication.getName(),
                extractRoles(authentication),
                "Accès authentifié autorisé."
        ));
    }

    @GetMapping("/admin")
    @Operation(summary = "Ressource protégée réservée ADMIN", description = "Nécessite un Access Token valide portant le rôle ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Accès ADMIN autorisé",
                    content = @Content(schema = @Schema(implementation = AuthCheckResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Token absent ou invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Rôle insuffisant (ex. USER)",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<AuthCheckResponseDto> admin(Authentication authentication) {
        return ResponseEntity.ok(new AuthCheckResponseDto(
                authentication.getName(),
                extractRoles(authentication),
                "Accès administrateur autorisé."
        ));
    }

    private List<String> extractRoles(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
    }
}
