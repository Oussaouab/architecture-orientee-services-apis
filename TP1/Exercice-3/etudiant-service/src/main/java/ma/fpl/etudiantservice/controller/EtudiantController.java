package ma.fpl.etudiantservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.fpl.etudiantservice.dto.RequestEtudiantDto;
import ma.fpl.etudiantservice.dto.ResponseEtudiantDto;
import ma.fpl.etudiantservice.exception.ApiErrorResponse;
import ma.fpl.etudiantservice.service.EtudiantService;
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
 * Contrôleur REST exposant le CRUD des étudiants enrichis par leur filière.
 */
@RestController
@RequestMapping("/api/etudiants")
@Tag(name = "Étudiants", description = "Opérations CRUD de gestion des étudiants avec enrichissement REST synchrone de la filière")
public class EtudiantController {

    private final EtudiantService etudiantService;

    public EtudiantController(EtudiantService etudiantService) {
        this.etudiantService = etudiantService;
    }

    @PostMapping
    @Operation(summary = "Inscrire un étudiant", description = "Crée un étudiant après vérification de l'unicité du CNE et de l'existence de la filière.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Étudiant créé",
                    content = @Content(schema = @Schema(implementation = ResponseEtudiantDto.class))),
            @ApiResponse(responseCode = "400", description = "Données invalides",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "CNE déjà existant ou filière inexistante",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "502", description = "Réponse distante invalide de filiere-service",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "503", description = "Service filiere-service indisponible",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<ResponseEtudiantDto> ajouter(@Valid @RequestBody RequestEtudiantDto dto) {
        ResponseEtudiantDto created = etudiantService.ajouter(dto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un étudiant", description = "Met à jour un étudiant après contrôle du CNE et de la filière.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Étudiant modifié",
                    content = @Content(schema = @Schema(implementation = ResponseEtudiantDto.class))),
            @ApiResponse(responseCode = "400", description = "Données invalides",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Étudiant introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "CNE déjà utilisé ou filière inexistante",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "502", description = "Réponse distante invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "503", description = "Service filiere-service indisponible",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<ResponseEtudiantDto> modifier(
            @Parameter(description = "Identifiant de l'étudiant", example = "1") @PathVariable Long id,
            @Valid @RequestBody RequestEtudiantDto dto) {
        return ResponseEntity.ok(etudiantService.modifier(id, dto));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un étudiant", description = "Supprime un étudiant de db_etudiants.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Étudiant supprimé"),
            @ApiResponse(responseCode = "404", description = "Étudiant introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> supprimer(
            @Parameter(description = "Identifiant de l'étudiant", example = "1") @PathVariable Long id) {
        etudiantService.supprimer(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un étudiant par ID", description = "Retourne l'étudiant enrichi avec les données de sa filière.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Étudiant trouvé",
                    content = @Content(schema = @Schema(implementation = ResponseEtudiantDto.class))),
            @ApiResponse(responseCode = "404", description = "Étudiant introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "La filière référencée a été supprimée",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "502", description = "Réponse distante invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "503", description = "Service filiere-service indisponible",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<ResponseEtudiantDto> afficherParId(
            @Parameter(description = "Identifiant de l'étudiant", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(etudiantService.afficherParId(id));
    }

    @GetMapping
    @Operation(summary = "Lister tous les étudiants", description = "Retourne la liste des étudiants, chacun enrichi avec sa filière.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des étudiants",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = ResponseEtudiantDto.class)))),
            @ApiResponse(responseCode = "409", description = "Une filière référencée n'existe plus",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "502", description = "Réponse distante invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "503", description = "Service filiere-service indisponible",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<List<ResponseEtudiantDto>> afficherTous() {
        return ResponseEntity.ok(etudiantService.afficherTous());
    }
}
