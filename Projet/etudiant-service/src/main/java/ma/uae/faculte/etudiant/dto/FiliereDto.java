package ma.uae.faculte.etudiant.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Représentation enrichie de la filière issue de la projection locale filieres_snapshot.
 */
public record FiliereDto(
        @Schema(description = "Identifiant de la filière", example = "1")
        Long id,

        @Schema(description = "Code unique de la filière", example = "DCC")
        String code,

        @Schema(description = "Libellé complet de la filière", example = "DevOps et Cloud Computing")
        String libelle,

        @Schema(description = "Statut actif ou supprimé de la filière", example = "true")
        boolean active
) {
}
