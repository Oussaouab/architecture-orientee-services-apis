package ma.fpl.filiereservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO d'entrée pour créer ou modifier une filière.
 */
@Schema(name = "RequestFiliereDto", description = "Données requises pour créer ou mettre à jour une filière")
public class RequestFiliereDto {

    @NotBlank(message = "Le code de la filière est obligatoire.")
    @Size(max = 30, message = "Le code ne doit pas dépasser 30 caractères.")
    @Schema(description = "Code unique de la filière", example = "DCC", requiredMode = Schema.RequiredMode.REQUIRED)
    private String code;

    @NotBlank(message = "Le libellé de la filière est obligatoire.")
    @Size(max = 150, message = "Le libellé ne doit pas dépasser 150 caractères.")
    @Schema(description = "Intitulé complet de la filière", example = "DevOps et Cloud Computing", requiredMode = Schema.RequiredMode.REQUIRED)
    private String libelle;

    public RequestFiliereDto() {
    }

    public RequestFiliereDto(String code, String libelle) {
        this.code = code;
        this.libelle = libelle;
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
