package ma.fpl.tp1ex2.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * DTO d'entrée utilisé lors de la création ou de la mise à jour d'un compte bancaire.
 */
@Schema(name = "RequestCompteDto", description = "Données requises pour créer ou modifier un compte bancaire")
public class RequestCompteDto {

    @NotBlank(message = "Le nom du titulaire est obligatoire.")
    @Size(max = 120, message = "Le nom ne doit pas dépasser 120 caractères.")
    @Schema(description = "Nom complet du titulaire", example = "Salma Bennani", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nom;

    @NotBlank(message = "Le numéro de téléphone est obligatoire.")
    @Pattern(regexp = "^[+]?[0-9\\s-]{6,20}$", message = "Le numéro de téléphone est invalide.")
    @Schema(description = "Numéro de téléphone du titulaire (conserve les zéros initiaux)", example = "0612345678", requiredMode = Schema.RequiredMode.REQUIRED)
    private String tel;

    @NotNull(message = "Le solde est obligatoire.")
    @DecimalMin(value = "0.00", inclusive = true, message = "Le solde ne peut pas être négatif.")
    @Digits(integer = 17, fraction = 2, message = "Le solde doit comporter au maximum 17 chiffres entiers et 2 décimales.")
    @Schema(description = "Solde initial ou mis à jour du compte (>= 0, max 2 décimales)", example = "1000.00", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal solde;

    public RequestCompteDto() {
    }

    public RequestCompteDto(String nom, String tel, BigDecimal solde) {
        this.nom = nom;
        this.tel = tel;
        this.solde = solde;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getTel() {
        return tel;
    }

    public void setTel(String tel) {
        this.tel = tel;
    }

    public BigDecimal getSolde() {
        return solde;
    }

    public void setSolde(BigDecimal solde) {
        this.solde = solde;
    }
}
