package ma.uae.faculte.filiere.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO de création ou modification d'une filière.
 */
public record RequestFiliereDto(
        @Schema(description = "Code unique de la filière", example = "MDCC")
        @NotBlank(message = "Le code de la filière est obligatoire.")
        @Size(max = 30, message = "Le code de la filière ne doit pas dépasser 30 caractères.")
        String code,

        @Schema(description = "Libellé complet de la filière", example = "Master DevOps & Cloud Computing")
        @NotBlank(message = "Le libellé de la filière est obligatoire.")
        @Size(max = 150, message = "Le libellé de la filière ne doit pas dépasser 150 caractères.")
        String libelle
) {
}
