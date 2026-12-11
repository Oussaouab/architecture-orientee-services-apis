package ma.fpl.etudiantservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * DTO de sortie enrichi incluant l'objet {@link FiliereDto}.
 */
@Schema(name = "ResponseEtudiantDto", description = "Représentation d'un étudiant enrichie des données de sa filière")
public class ResponseEtudiantDto {

    @Schema(description = "Identifiant unique de l'étudiant", example = "1")
    private Long id;

    @Schema(description = "Nom de famille", example = "EL AMRANI")
    private String nom;

    @Schema(description = "Prénom", example = "Ali")
    private String prenom;

    @Schema(description = "Code National de l'Étudiant", example = "P123456789")
    private String cne;

    @Schema(description = "Filière associée obtenue depuis filiere-service")
    private FiliereDto filiere;

    public ResponseEtudiantDto() {
    }

    public ResponseEtudiantDto(Long id, String nom, String prenom, String cne, FiliereDto filiere) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.cne = cne;
        this.filiere = filiere;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public FiliereDto getFiliere() {
        return filiere;
    }

    public void setFiliere(FiliereDto filiere) {
        this.filiere = filiere;
    }
}
