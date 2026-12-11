package ma.fpl.etudiantservice.mapper;

import ma.fpl.etudiantservice.dto.FiliereDto;
import ma.fpl.etudiantservice.dto.RequestEtudiantDto;
import ma.fpl.etudiantservice.dto.ResponseEtudiantDto;
import ma.fpl.etudiantservice.entities.Etudiant;
import org.springframework.stereotype.Component;

/**
 * Mapper entre l'entité {@link Etudiant} et ses DTOs.
 */
@Component
public class EtudiantMapper {

    public ResponseEtudiantDto toDto(Etudiant etudiant, FiliereDto filiere) {
        if (etudiant == null) {
            return null;
        }
        return new ResponseEtudiantDto(
                etudiant.getId(),
                etudiant.getNom(),
                etudiant.getPrenom(),
                etudiant.getCne(),
                filiere
        );
    }

    public Etudiant toEntity(RequestEtudiantDto dto) {
        if (dto == null) {
            return null;
        }
        Etudiant etudiant = new Etudiant();
        updateEntity(etudiant, dto);
        return etudiant;
    }

    public void updateEntity(Etudiant etudiant, RequestEtudiantDto dto) {
        etudiant.setNom(dto.getNom().trim());
        etudiant.setPrenom(dto.getPrenom().trim());
        etudiant.setCne(dto.getCne().trim());
        etudiant.setFiliereId(dto.getFiliereId());
    }
}
