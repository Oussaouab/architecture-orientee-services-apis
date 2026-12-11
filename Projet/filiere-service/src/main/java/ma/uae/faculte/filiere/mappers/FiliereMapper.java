package ma.uae.faculte.filiere.mappers;

import ma.uae.faculte.filiere.dto.RequestFiliereDto;
import ma.uae.faculte.filiere.dto.ResponseFiliereDto;
import ma.uae.faculte.filiere.entities.Filiere;
import org.springframework.stereotype.Component;

/**
 * Convertisseur entre entité Filiere et DTO REST.
 */
@Component
public class FiliereMapper {

    public Filiere toEntity(RequestFiliereDto dto) {
        Filiere filiere = new Filiere();
        filiere.setCode(dto.code().trim());
        filiere.setLibelle(dto.libelle().trim());
        return filiere;
    }

    public void updateEntity(Filiere entity, RequestFiliereDto dto) {
        entity.setCode(dto.code().trim());
        entity.setLibelle(dto.libelle().trim());
    }

    public ResponseFiliereDto toDto(Filiere entity) {
        return new ResponseFiliereDto(entity.getId(), entity.getCode(), entity.getLibelle());
    }
}
