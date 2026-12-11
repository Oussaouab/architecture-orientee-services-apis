package ma.uae.faculte.filiere.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.uae.faculte.filiere.dto.ApiErrorResponse;
import ma.uae.faculte.filiere.dto.RequestFiliereDto;
import ma.uae.faculte.filiere.dto.ResponseFiliereDto;
import ma.uae.faculte.filiere.service.FiliereService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Contrôleur REST CRUD des filières universitaires.
 */
@RestController
@RequestMapping("/api/filieres")
@Tag(name = "Filières", description = "Gestion CRUD des filières universitaires et publication d'événements Kafka")
public class FiliereController {

    private final FiliereService filiereService;

    public FiliereController(FiliereService filiereService) {
        this.filiereService = filiereService;
    }

    @Operation(summary = "Créer une filière", description = "Crée une nouvelle filière (rôle ADMIN requis) et publie un événement CREATED sur Kafka après commit.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Filière créée",
                    content = @Content(schema = @Schema(implementation = ResponseFiliereDto.class))),
            @ApiResponse(responseCode = "400", description = "Données invalides",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentification requise ou jeton invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Code de filière déjà utilisé",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<ResponseFiliereDto> creer(@Valid @RequestBody RequestFiliereDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(filiereService.creer(dto));
    }

    @Operation(summary = "Lister toutes les filières", description = "Retourne la liste complète des filières (rôle ADMIN requis).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des filières retournée",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = ResponseFiliereDto.class)))),
            @ApiResponse(responseCode = "401", description = "Authentification requise ou jeton invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping
    public ResponseEntity<List<ResponseFiliereDto>> listerToutes() {
        return ResponseEntity.ok(filiereService.listerToutes());
    }

    @Operation(summary = "Consulter une filière par identifiant", description = "Retourne le détail d'une filière (utilisateur authentifié USER ou ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Filière trouvée",
                    content = @Content(schema = @Schema(implementation = ResponseFiliereDto.class))),
            @ApiResponse(responseCode = "400", description = "Identifiant invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentification requise ou jeton invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Filière introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<ResponseFiliereDto> consulterParId(@PathVariable Long id) {
        return ResponseEntity.ok(filiereService.consulterParId(id));
    }

    @Operation(summary = "Modifier une filière", description = "Met à jour une filière existante (rôle ADMIN requis) et publie un événement UPDATED sur Kafka après commit.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Filière mise à jour",
                    content = @Content(schema = @Schema(implementation = ResponseFiliereDto.class))),
            @ApiResponse(responseCode = "400", description = "Données ou identifiant invalides",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentification requise ou jeton invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Filière introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Code de filière déjà utilisé",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping("/{id}")
    public ResponseEntity<ResponseFiliereDto> modifier(
            @PathVariable Long id,
            @Valid @RequestBody RequestFiliereDto dto) {
        return ResponseEntity.ok(filiereService.modifier(id, dto));
    }

    @Operation(summary = "Supprimer une filière", description = "Supprime une filière (rôle ADMIN requis) et publie un événement DELETED sur Kafka après commit.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Filière supprimée"),
            @ApiResponse(responseCode = "400", description = "Identifiant invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentification requise ou jeton invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Filière introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        filiereService.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
