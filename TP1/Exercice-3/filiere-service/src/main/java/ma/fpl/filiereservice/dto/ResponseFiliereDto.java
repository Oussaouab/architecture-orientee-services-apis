package ma.fpl.filiereservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * DTO de sortie représentant une filière.
 */
@Schema(name = "ResponseFiliereDto", description = "Représentation publique d'une filière")
public class ResponseFiliereDto {

    @Schema(description = "Identifiant unique de la filière", example = "1")
    private Long id;

    @Schema(description = "Code unique de la filière", example = "DCC")
    private String code;

    @Schema(description = "Intitulé de la filière", example = "DevOps et Cloud Computing")
    private String libelle;

    public ResponseFiliereDto() {
    }

    public ResponseFiliereDto(Long id, String code, String libelle) {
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
