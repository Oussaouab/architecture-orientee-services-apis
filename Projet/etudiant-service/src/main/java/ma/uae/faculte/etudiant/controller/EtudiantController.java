package ma.uae.faculte.etudiant.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.uae.faculte.etudiant.dto.ApiErrorResponse;
import ma.uae.faculte.etudiant.dto.RequestEtudiantDto;
import ma.uae.faculte.etudiant.dto.ResponseEtudiantDto;
import ma.uae.faculte.etudiant.service.EtudiantService;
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
 * Contrôleur REST CRUD des étudiants enrichis depuis la projection locale des filières.
 */
@RestController
@RequestMapping("/api/etudiants")
@Tag(name = "Étudiants", description = "Gestion CRUD des étudiants et enrichissement depuis la projection locale Kafka")
public class EtudiantController {

    private final EtudiantService etudiantService;

    public EtudiantController(EtudiantService etudiantService) {
        this.etudiantService = etudiantService;
    }

    @Operation(summary = "Inscrire un étudiant", description = "Crée un étudiant (rôle ADMIN requis) si le CNE est unique et la filière active dans la projection locale.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Étudiant créé",
                    content = @Content(schema = @Schema(implementation = ResponseEtudiantDto.class))),
            @ApiResponse(responseCode = "400", description = "Données invalides",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentification requise ou jeton invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "CNE déjà utilisé ou filière absente/inactive",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<ResponseEtudiantDto> creer(@Valid @RequestBody RequestEtudiantDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(etudiantService.creer(dto));
    }

    @Operation(summary = "Lister tous les étudiants", description = "Retourne la liste des étudiants enrichis avec leur filière (rôle ADMIN requis).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des étudiants retournée",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = ResponseEtudiantDto.class)))),
            @ApiResponse(responseCode = "401", description = "Authentification requise ou jeton invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping
    public ResponseEntity<List<ResponseEtudiantDto>> listerTous() {
        return ResponseEntity.ok(etudiantService.listerTous());
    }

    @Operation(summary = "Consulter un étudiant par identifiant", description = "Retourne un étudiant avec sa filière enrichie (utilisateur authentifié USER ou ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Étudiant trouvé",
                    content = @Content(schema = @Schema(implementation = ResponseEtudiantDto.class))),
            @ApiResponse(responseCode = "400", description = "Identifiant invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentification requise ou jeton invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Étudiant introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<ResponseEtudiantDto> consulterParId(@PathVariable Long id) {
        return ResponseEntity.ok(etudiantService.consulterParId(id));
    }

    @Operation(summary = "Modifier un étudiant", description = "Met à jour un étudiant existant (rôle ADMIN requis) vers une filière active.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Étudiant mis à jour",
                    content = @Content(schema = @Schema(implementation = ResponseEtudiantDto.class))),
            @ApiResponse(responseCode = "400", description = "Données ou identifiant invalides",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentification requise ou jeton invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Étudiant introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "CNE déjà utilisé ou filière absente/inactive",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping("/{id}")
    public ResponseEntity<ResponseEtudiantDto> modifier(
            @PathVariable Long id,
            @Valid @RequestBody RequestEtudiantDto dto) {
        return ResponseEntity.ok(etudiantService.modifier(id, dto));
    }

    @Operation(summary = "Supprimer un étudiant", description = "Supprime un étudiant par identifiant (rôle ADMIN requis).")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Étudiant supprimé"),
            @ApiResponse(responseCode = "400", description = "Identifiant invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentification requise ou jeton invalide",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Étudiant introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        etudiantService.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
