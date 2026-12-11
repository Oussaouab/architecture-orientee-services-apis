package ma.fpl.etudiantservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * DTO d'entrée pour créer ou modifier un étudiant.
 */
@Schema(name = "RequestEtudiantDto", description = "Données requises pour inscrire ou modifier un étudiant")
public class RequestEtudiantDto {

    @NotBlank(message = "Le nom de l'étudiant est obligatoire.")
    @Size(max = 80, message = "Le nom ne doit pas dépasser 80 caractères.")
    @Schema(description = "Nom de famille de l'étudiant", example = "EL AMRANI", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nom;

    @NotBlank(message = "Le prénom de l'étudiant est obligatoire.")
    @Size(max = 80, message = "Le prénom ne doit pas dépasser 80 caractères.")
    @Schema(description = "Prénom de l'étudiant", example = "Ali", requiredMode = Schema.RequiredMode.REQUIRED)
    private String prenom;

    @NotBlank(message = "Le CNE est obligatoire.")
    @Size(max = 30, message = "Le CNE ne doit pas dépasser 30 caractères.")
    @Schema(description = "Code National de l'Étudiant (unique)", example = "P123456789", requiredMode = Schema.RequiredMode.REQUIRED)
    private String cne;

    @NotNull(message = "L'identifiant de la filière est obligatoire.")
    @Positive(message = "L'identifiant de la filière doit être strictement positif.")
    @Schema(description = "Identifiant de la filière existante", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long filiereId;

    public RequestEtudiantDto() {
    }

    public RequestEtudiantDto(String nom, String prenom, String cne, Long filiereId) {
        this.nom = nom;
        this.prenom = prenom;
        this.cne = cne;
        this.filiereId = filiereId;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getCne() {
        return cne;
    }

    public void setCne(String cne) {
        this.cne = cne;
    }

    public Long getFiliereId() {
        return filiereId;
    }

    public void setFiliereId(Long filiereId) {
        this.filiereId = filiereId;
    }
}
