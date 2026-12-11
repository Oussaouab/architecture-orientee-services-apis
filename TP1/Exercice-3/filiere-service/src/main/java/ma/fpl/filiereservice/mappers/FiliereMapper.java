package ma.fpl.filiereservice.mappers;

import ma.fpl.filiereservice.dto.RequestFiliereDto;
import ma.fpl.filiereservice.dto.ResponseFiliereDto;
import ma.fpl.filiereservice.entities.Filiere;
import org.springframework.stereotype.Component;

/**
 * Mapper entre l'entité {@link Filiere} et ses DTOs.
 */
@Component
public class FiliereMapper {

    public ResponseFiliereDto toDto(Filiere filiere) {
        if (filiere == null) {
            return null;
        }
        return new ResponseFiliereDto(filiere.getId(), filiere.getCode(), filiere.getLibelle());
    }

    public Filiere toEntity(RequestFiliereDto dto) {
        if (dto == null) {
            return null;
        }
        Filiere filiere = new Filiere();
        updateEntity(filiere, dto);
        return filiere;
    }

    public void updateEntity(Filiere filiere, RequestFiliereDto dto) {
        filiere.setCode(dto.getCode().trim());
        filiere.setLibelle(dto.getLibelle().trim());
    }
}
