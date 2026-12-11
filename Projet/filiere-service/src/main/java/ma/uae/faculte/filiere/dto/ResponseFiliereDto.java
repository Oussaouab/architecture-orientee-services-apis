package ma.uae.faculte.filiere.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * DTO de réponse représentant une filière.
 */
public record ResponseFiliereDto(
        @Schema(description = "Identifiant unique de la filière", example = "1")
        Long id,

        @Schema(description = "Code unique de la filière", example = "MDCC")
        String code,

        @Schema(description = "Libellé complet de la filière", example = "Master DevOps & Cloud Computing")
        String libelle
) {
}
