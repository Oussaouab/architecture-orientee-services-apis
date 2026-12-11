package ma.fpl.filiereservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.fpl.filiereservice.dto.RequestFiliereDto;
import ma.fpl.filiereservice.dto.ResponseFiliereDto;
import ma.fpl.filiereservice.exception.ApiErrorResponse;
import ma.fpl.filiereservice.service.FiliereService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Contrôleur REST exposant le CRUD des filières.
 */
@RestController
@RequestMapping("/api/filieres")
@Tag(name = "Filières", description = "Opérations CRUD de gestion des filières universitaires")
public class FiliereController {

    private final FiliereService filiereService;

    public FiliereController(FiliereService filiereService) {
        this.filiereService = filiereService;
    }

    @PostMapping
    @Operation(summary = "Créer une filière", description = "Crée une filière avec un code unique.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Filière créée",
                    content = @Content(schema = @Schema(implementation = ResponseFiliereDto.class))),
            @ApiResponse(responseCode = "400", description = "Données invalides",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Code de filière déjà existant",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<ResponseFiliereDto> ajouter(@Valid @RequestBody RequestFiliereDto dto) {
        ResponseFiliereDto created = filiereService.ajouter(dto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une filière", description = "Met à jour le code et le libellé d'une filière existante.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Filière modifiée",
                    content = @Content(schema = @Schema(implementation = ResponseFiliereDto.class))),
            @ApiResponse(responseCode = "400", description = "Données invalides",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Filière introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Code déjà utilisé par une autre filière",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<ResponseFiliereDto> modifier(
            @Parameter(description = "Identifiant de la filière", example = "1") @PathVariable Long id,
            @Valid @RequestBody RequestFiliereDto dto) {
        return ResponseEntity.ok(filiereService.modifier(id, dto));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une filière", description = "Supprime une filière sans supprimer les étudiants d'autres services.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Filière supprimée"),
            @ApiResponse(responseCode = "404", description = "Filière introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> supprimer(
            @Parameter(description = "Identifiant de la filière", example = "1") @PathVariable Long id) {
        filiereService.supprimer(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une filière", description = "Retourne une filière par son identifiant.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Filière trouvée",
                    content = @Content(schema = @Schema(implementation = ResponseFiliereDto.class))),
            @ApiResponse(responseCode = "404", description = "Filière introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<ResponseFiliereDto> afficherParId(
            @Parameter(description = "Identifiant de la filière", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(filiereService.afficherParId(id));
    }

    @GetMapping
    @Operation(summary = "Lister toutes les filières", description = "Retourne l'ensemble des filières.")
    @ApiResponse(responseCode = "200", description = "Liste des filières",
            content = @Content(array = @ArraySchema(schema = @Schema(implementation = ResponseFiliereDto.class))))
    public ResponseEntity<List<ResponseFiliereDto>> afficherToutes() {
        return ResponseEntity.ok(filiereService.afficherToutes());
    }
}
