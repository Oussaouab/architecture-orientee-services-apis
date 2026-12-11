package ma.uae.faculte.etudiant.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Projection locale des filières alimentée exclusivement par les événements Kafka de filiere-service.
 */
@Entity
@Table(name = "filieres_snapshot")
public class FiliereSnapshot {

    @Id
    private Long id;

    @Column(nullable = false, length = 30)
    private String code;

    @Column(nullable = false, length = 150)
    private String libelle;

    @Column(nullable = false)
    private boolean active;

    public FiliereSnapshot() {
    }

    public FiliereSnapshot(Long id, String code, String libelle, boolean active) {
        this.id = id;
        this.code = code;
        this.libelle = libelle;
        this.active = active;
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

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
