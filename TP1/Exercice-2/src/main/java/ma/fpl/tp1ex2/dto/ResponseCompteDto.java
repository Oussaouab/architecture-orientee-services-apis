package ma.fpl.tp1ex2.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * DTO de sortie exposant les informations d'un compte bancaire sans dévoiler l'entité JPA.
 */
@Schema(name = "ResponseCompteDto", description = "Représentation publique d'un compte bancaire")
public class ResponseCompteDto {

    @Schema(description = "Identifiant unique du compte", example = "1")
    private Long id;

    @Schema(description = "Nom complet du titulaire", example = "Salma Bennani")
    private String nom;

    @Schema(description = "Numéro de téléphone du titulaire", example = "0612345678")
    private String tel;

    @Schema(description = "Solde actuel du compte", example = "1000.00")
    private BigDecimal solde;

    public ResponseCompteDto() {
    }

    public ResponseCompteDto(Long id, String nom, String tel, BigDecimal solde) {
        this.id = id;
        this.nom = nom;
        this.tel = tel;
        this.solde = solde;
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
