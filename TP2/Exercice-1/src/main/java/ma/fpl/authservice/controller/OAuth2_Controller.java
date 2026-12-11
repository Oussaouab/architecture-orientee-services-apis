package ma.fpl.authservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.fpl.authservice.dto.LoginRequestDto;
import ma.fpl.authservice.dto.RefreshTokenRequestDto;
import ma.fpl.authservice.dto.TokenResponseDto;
import ma.fpl.authservice.exception.ApiErrorResponse;
import ma.fpl.authservice.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Contrôleur d'authentification et de renouvellement de jetons JWT (orthographe exacte de l'énoncé).
 */
@RestController
@Tag(name = "Authentification JWT", description = "Endpoints publics d'émission (/Login) et de renouvellement (/RefreToken) de jetons JWT")
public class OAuth2_Controller {

    private final AuthService authService;

    public OAuth2_Controller(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/Login")
    @Operation(summary = "Authentifier un utilisateur", description = "Valide les identifiants via AuthenticationManager et retourne Access_Token et Refresh_Token.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authentification réussie",
                    content = @Content(schema = @Schema(implementation = TokenResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Champs obligatoires manquants ou JSON invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Identifiants incorrects ou utilisateur inconnu",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<TokenResponseDto> login(@Valid @RequestBody LoginRequestDto request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/RefreToken")
    @Operation(summary = "Renouveler l'Access Token", description = "Valide le Refresh_Token RSA et émet un nouvel Access_Token en conservant le Refresh_Token valide.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Access Token renouvelé avec succès",
                    content = @Content(schema = @Schema(implementation = TokenResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Champ Refresh_Token manquant ou invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Refresh Token expiré, falsifié ou remplacé par un Access Token",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<TokenResponseDto> refreshToken(@Valid @RequestBody RefreshTokenRequestDto request) {
        return ResponseEntity.ok(authService.refreshToken(request));
    }
}
