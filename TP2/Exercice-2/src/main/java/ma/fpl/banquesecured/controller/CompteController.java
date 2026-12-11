package ma.fpl.banquesecured.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.fpl.banquesecured.configuration.OpenApiConfig;
import ma.fpl.banquesecured.dto.RequestCompteDto;
import ma.fpl.banquesecured.dto.ResponseCompteDto;
import ma.fpl.banquesecured.exception.ApiErrorResponse;
import ma.fpl.banquesecured.service.CompteService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

/**
 * Contrôleur REST sécurisé exposant les opérations bancaires sur /api/comptes.
 */
@RestController
@RequestMapping("/api/comptes")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME_NAME)
@Tag(name = "Comptes bancaires sécurisés", description = "Opérations CRUD, crédit, débit et solde protégées par JWT RS256")
public class CompteController {

    private final CompteService compteService;

    public CompteController(CompteService compteService) {
        this.compteService = compteService;
    }

    @PostMapping
    @Operation(summary = "Créer un compte bancaire (Rôle requis : ADMIN)",
            description = "Réservé au rôle ADMIN. Crée un compte avec un solde initial positif ou nul.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Compte créé",
                    content = @Content(schema = @Schema(implementation = ResponseCompteDto.class))),
            @ApiResponse(responseCode = "400", description = "Données invalides ou solde négatif",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Access Token absent ou invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<ResponseCompteDto> ajouterCompte(@Valid @RequestBody RequestCompteDto dto) {
        ResponseCompteDto created = compteService.ajouterCompte(dto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un compte bancaire (Rôle requis : ADMIN)",
            description = "Réservé au rôle ADMIN. Met à jour les informations générales d'un compte.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Compte modifié",
                    content = @Content(schema = @Schema(implementation = ResponseCompteDto.class))),
            @ApiResponse(responseCode = "400", description = "Données invalides",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Access Token absent ou invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Compte introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<ResponseCompteDto> modifierCompte(
            @Parameter(description = "Identifiant du compte", example = "1") @PathVariable Long id,
            @Valid @RequestBody RequestCompteDto dto) {
        return ResponseEntity.ok(compteService.modifierCompte(id, dto));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un compte bancaire (Rôle requis : ADMIN)",
            description = "Réservé au rôle ADMIN. Supprime un compte existant.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Compte supprimé"),
            @ApiResponse(responseCode = "401", description = "Access Token absent ou invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Compte introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> supprimerCompte(
            @Parameter(description = "Identifiant du compte", example = "1") @PathVariable Long id) {
        compteService.supprimerCompte(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @Operation(summary = "Lister tous les comptes (Rôle requis : ADMIN)",
            description = "Réservé au rôle ADMIN. Retourne la liste complète des comptes.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des comptes",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = ResponseCompteDto.class)))),
            @ApiResponse(responseCode = "401", description = "Access Token absent ou invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<List<ResponseCompteDto>> getComptes() {
        return ResponseEntity.ok(compteService.getComptes());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un compte par ID (Tout utilisateur authentifié : ADMIN ou USER)",
            description = "Accessible aux rôles ADMIN et USER.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Compte trouvé",
                    content = @Content(schema = @Schema(implementation = ResponseCompteDto.class))),
            @ApiResponse(responseCode = "401", description = "Access Token absent ou invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Compte introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<ResponseCompteDto> getCompte(
            @Parameter(description = "Identifiant du compte", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(compteService.getCompte(id));
    }

    @PutMapping("/{id}/credit")
    @Operation(summary = "Créditer un compte (Tout utilisateur authentifié : ADMIN ou USER)",
            description = "Accessible aux rôles ADMIN et USER. Ajoute un montant strictement positif.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Compte crédité",
                    content = @Content(schema = @Schema(implementation = ResponseCompteDto.class))),
            @ApiResponse(responseCode = "400", description = "Montant invalide, nul ou négatif",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Access Token absent ou invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Compte introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<ResponseCompteDto> credit(
            @Parameter(description = "Identifiant du compte", example = "1") @PathVariable Long id,
            @Parameter(description = "Montant à créditer (> 0, max 2 décimales)", example = "500.00") @RequestParam BigDecimal montant) {
        return ResponseEntity.ok(compteService.crediter(id, montant));
    }

    @PutMapping("/{id}/debit")
    @Operation(summary = "Débiter un compte (Tout utilisateur authentifié : ADMIN ou USER)",
            description = "Accessible aux rôles ADMIN et USER. Soustrait un montant strictement positif si le solde suffit.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Compte débité",
                    content = @Content(schema = @Schema(implementation = ResponseCompteDto.class))),
            @ApiResponse(responseCode = "400", description = "Montant invalide, nul ou négatif",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Access Token absent ou invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Compte introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Solde insuffisant",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<ResponseCompteDto> debit(
            @Parameter(description = "Identifiant du compte", example = "1") @PathVariable Long id,
            @Parameter(description = "Montant à débiter (> 0, max 2 décimales)", example = "300.00") @RequestParam BigDecimal montant) {
        return ResponseEntity.ok(compteService.debiter(id, montant));
    }

    @GetMapping("/{id}/solde")
    @Operation(summary = "Consulter le solde d'un compte (Tout utilisateur authentifié : ADMIN ou USER)",
            description = "Accessible aux rôles ADMIN et USER.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Solde retourné"),
            @ApiResponse(responseCode = "401", description = "Access Token absent ou invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Compte introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<BigDecimal> solde(
            @Parameter(description = "Identifiant du compte", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(compteService.solde(id));
    }
}
