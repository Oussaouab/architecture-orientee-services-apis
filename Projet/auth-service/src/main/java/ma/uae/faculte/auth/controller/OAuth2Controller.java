package ma.uae.faculte.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.uae.faculte.auth.dto.ApiErrorResponse;
import ma.uae.faculte.auth.dto.LoginRequest;
import ma.uae.faculte.auth.dto.RefreshTokenRequest;
import ma.uae.faculte.auth.dto.TokenResponse;
import ma.uae.faculte.auth.service.TokenService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Contrôleur REST exposant les endpoints d'authentification et de renouvellement de jetons.
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentification JWT", description = "Émission et renouvellement des Access Tokens et Refresh Tokens RS256")
public class OAuth2Controller {

    private final TokenService tokenService;

    public OAuth2Controller(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Operation(summary = "Authentifier un utilisateur", description = "Vérifie les identifiants et retourne une paire Access Token / Refresh Token.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authentification réussie",
                    content = @Content(schema = @Schema(implementation = TokenResponse.class))),
            @ApiResponse(responseCode = "400", description = "Requête invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Identifiants incorrects",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(tokenService.authenticate(request));
    }

    @Operation(summary = "Renouveler les jetons", description = "Valide un Refresh Token et émet une nouvelle paire Access Token / Refresh Token.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Renouvellement réussi",
                    content = @Content(schema = @Schema(implementation = TokenResponse.class))),
            @ApiResponse(responseCode = "400", description = "Requête invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Refresh Token invalide, expiré ou de type access",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(tokenService.refresh(request));
    }
}
