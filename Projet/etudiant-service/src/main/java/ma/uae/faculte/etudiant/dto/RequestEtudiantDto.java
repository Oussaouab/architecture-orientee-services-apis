package ma.uae.faculte.etudiant.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * DTO de création ou modification d'un étudiant.
 */
public record RequestEtudiantDto(
        @Schema(description = "Nom de famille de l'étudiant", example = "EL AMRANI")
        @NotBlank(message = "Le nom de l'étudiant est obligatoire.")
        @Size(max = 100, message = "Le nom de l'étudiant ne doit pas dépasser 100 caractères.")
        String nom,

        @Schema(description = "Prénom de l'étudiant", example = "Ali")
        @NotBlank(message = "Le prénom de l'étudiant est obligatoire.")
        @Size(max = 100, message = "Le prénom de l'étudiant ne doit pas dépasser 100 caractères.")
        String prenom,

        @Schema(description = "Code National de l'Étudiant (CNE) unique", example = "P123456789")
        @NotBlank(message = "Le CNE est obligatoire.")
        @Size(max = 30, message = "Le CNE ne doit pas dépasser 30 caractères.")
        String cne,

        @Schema(description = "Identifiant de la filière active dans la projection locale", example = "1")
        @NotNull(message = "L'identifiant de la filière est obligatoire.")
        @Positive(message = "L'identifiant de la filière doit être strictement positif.")
        Long filiereId
) {
}
