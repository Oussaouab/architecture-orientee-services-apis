package ma.uae.faculte.etudiant.mappers;

import ma.uae.faculte.etudiant.dto.FiliereDto;
import ma.uae.faculte.etudiant.dto.RequestEtudiantDto;
import ma.uae.faculte.etudiant.dto.ResponseEtudiantDto;
import ma.uae.faculte.etudiant.entities.Etudiant;
import ma.uae.faculte.etudiant.entities.FiliereSnapshot;
import org.springframework.stereotype.Component;

/**
 * Convertisseur entre entités JPA (Etudiant, FiliereSnapshot) et DTO REST enrichis.
 */
@Component
public class EtudiantMapper {

    public Etudiant toEntity(RequestEtudiantDto dto) {
        Etudiant etudiant = new Etudiant();
        updateEntity(etudiant, dto);
        return etudiant;
    }

    public void updateEntity(Etudiant entity, RequestEtudiantDto dto) {
        entity.setNom(dto.nom().trim());
        entity.setPrenom(dto.prenom().trim());
        entity.setCne(dto.cne().trim());
        entity.setFiliereId(dto.filiereId());
    }

    public ResponseEtudiantDto toDto(Etudiant entity, FiliereSnapshot snapshot) {
        FiliereDto filiereDto = new FiliereDto(
                snapshot.getId(),
                snapshot.getCode(),
                snapshot.getLibelle(),
                snapshot.isActive()
        );
        return new ResponseEtudiantDto(
                entity.getId(),
                entity.getNom(),
                entity.getPrenom(),
                entity.getCne(),
                filiereDto
        );
    }
}
