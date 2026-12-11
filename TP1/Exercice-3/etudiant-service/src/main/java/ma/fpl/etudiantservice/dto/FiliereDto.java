package ma.fpl.etudiantservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * DTO représentant les données d'une filière reçues depuis filiere-service.
 */
@Schema(name = "FiliereDto", description = "Informations de la filière associées à l'étudiant")
public class FiliereDto {

    @Schema(description = "Identifiant de la filière", example = "1")
    private Long id;

    @Schema(description = "Code de la filière", example = "DCC")
    private String code;

    @Schema(description = "Libellé de la filière", example = "DevOps et Cloud Computing")
    private String libelle;

    public FiliereDto() {
    }

    public FiliereDto(Long id, String code, String libelle) {
        this.id = id;
        this.code = code;
        this.libelle = libelle;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }
}
