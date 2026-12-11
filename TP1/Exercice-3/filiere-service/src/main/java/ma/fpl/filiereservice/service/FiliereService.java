package ma.fpl.filiereservice.service;

import ma.fpl.filiereservice.dto.RequestFiliereDto;
import ma.fpl.filiereservice.dto.ResponseFiliereDto;
import ma.fpl.filiereservice.entities.Filiere;
import ma.fpl.filiereservice.exception.DuplicateFiliereCodeException;
import ma.fpl.filiereservice.exception.FiliereNotFoundException;
import ma.fpl.filiereservice.mappers.FiliereMapper;
import ma.fpl.filiereservice.repository.FiliereRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service métier gérant les opérations CRUD des filières.
 */
@Service
@Transactional(readOnly = true)
public class FiliereService {

    private final FiliereRepository filiereRepository;
    private final FiliereMapper filiereMapper;

    public FiliereService(FiliereRepository filiereRepository, FiliereMapper filiereMapper) {
        this.filiereRepository = filiereRepository;
        this.filiereMapper = filiereMapper;
    }

    @Transactional
    public ResponseFiliereDto ajouter(RequestFiliereDto dto) {
        String code = dto.getCode().trim();
        if (filiereRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateFiliereCodeException(code);
        }
        Filiere saved = filiereRepository.save(filiereMapper.toEntity(dto));
        return filiereMapper.toDto(saved);
    }

    @Transactional
    public ResponseFiliereDto modifier(Long id, RequestFiliereDto dto) {
        Filiere filiere = trouverFiliere(id);
        String code = dto.getCode().trim();
        if (filiereRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new DuplicateFiliereCodeException(code);
        }
        filiereMapper.updateEntity(filiere, dto);
        Filiere updated = filiereRepository.save(filiere);
        return filiereMapper.toDto(updated);
    }

    @Transactional
    public void supprimer(Long id) {
        Filiere filiere = trouverFiliere(id);
        filiereRepository.delete(filiere);
    }

    public ResponseFiliereDto afficherParId(Long id) {
        return filiereMapper.toDto(trouverFiliere(id));
    }

    public List<ResponseFiliereDto> afficherToutes() {
        return filiereRepository.findAll()
                .stream()
                .map(filiereMapper::toDto)
                .toList();
    }

    private Filiere trouverFiliere(Long id) {
        return filiereRepository.findById(id)
                .orElseThrow(() -> new FiliereNotFoundException(id));
    }
}
