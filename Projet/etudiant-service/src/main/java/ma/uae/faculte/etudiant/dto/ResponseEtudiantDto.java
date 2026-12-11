package ma.uae.faculte.etudiant.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * DTO de réponse représentant un étudiant enrichi avec sa filière issue de la projection locale.
 */
public record ResponseEtudiantDto(
        @Schema(description = "Identifiant unique de l'étudiant", example = "1")
        Long id,

        @Schema(description = "Nom de famille de l'étudiant", example = "EL AMRANI")
        String nom,

        @Schema(description = "Prénom de l'étudiant", example = "Ali")
        String prenom,

        @Schema(description = "Code National de l'Étudiant (CNE)", example = "P123456789")
        String cne,

        @Schema(description = "Informations de filière issues de la projection locale Kafka")
        FiliereDto filiere
) {
}
