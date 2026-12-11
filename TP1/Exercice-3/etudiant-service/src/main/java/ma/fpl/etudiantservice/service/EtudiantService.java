package ma.fpl.etudiantservice.service;

import ma.fpl.etudiantservice.clients.FiliereClient;
import ma.fpl.etudiantservice.dto.FiliereDto;
import ma.fpl.etudiantservice.dto.RequestEtudiantDto;
import ma.fpl.etudiantservice.dto.ResponseEtudiantDto;
import ma.fpl.etudiantservice.entities.Etudiant;
import ma.fpl.etudiantservice.exception.DuplicateCneException;
import ma.fpl.etudiantservice.exception.EtudiantNotFoundException;
import ma.fpl.etudiantservice.mapper.EtudiantMapper;
import ma.fpl.etudiantservice.repository.EtudiantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service métier gérant les étudiants et l'enrichissement synchrone avec leur filière.
 */
@Service
@Transactional(readOnly = true)
public class EtudiantService {

    private final EtudiantRepository etudiantRepository;
    private final EtudiantMapper etudiantMapper;
    private final FiliereClient filiereClient;

    public EtudiantService(EtudiantRepository etudiantRepository,
                           EtudiantMapper etudiantMapper,
                           FiliereClient filiereClient) {
        this.etudiantRepository = etudiantRepository;
        this.etudiantMapper = etudiantMapper;
        this.filiereClient = filiereClient;
    }

    @Transactional
    public ResponseEtudiantDto ajouter(RequestEtudiantDto dto) {
        String cne = dto.getCne().trim();
        if (etudiantRepository.existsByCneIgnoreCase(cne)) {
            throw new DuplicateCneException(cne);
        }
        FiliereDto filiereDto = filiereClient.getFiliere(dto.getFiliereId());
        Etudiant saved = etudiantRepository.save(etudiantMapper.toEntity(dto));
        return etudiantMapper.toDto(saved, filiereDto);
    }

    @Transactional
    public ResponseEtudiantDto modifier(Long id, RequestEtudiantDto dto) {
        Etudiant etudiant = trouverEtudiant(id);
        String cne = dto.getCne().trim();
        if (etudiantRepository.existsByCneIgnoreCaseAndIdNot(cne, id)) {
            throw new DuplicateCneException(cne);
        }
        // Vérifier l'existence de la filière avant toute modification en base
        FiliereDto filiereDto = filiereClient.getFiliere(dto.getFiliereId());
        etudiantMapper.updateEntity(etudiant, dto);
        Etudiant updated = etudiantRepository.save(etudiant);
        return etudiantMapper.toDto(updated, filiereDto);
    }

    @Transactional
    public void supprimer(Long id) {
        Etudiant etudiant = trouverEtudiant(id);
        etudiantRepository.delete(etudiant);
    }

    public ResponseEtudiantDto afficherParId(Long id) {
        Etudiant etudiant = trouverEtudiant(id);
        FiliereDto filiereDto = filiereClient.getFiliere(etudiant.getFiliereId());
        return etudiantMapper.toDto(etudiant, filiereDto);
    }

    public List<ResponseEtudiantDto> afficherTous() {
        return etudiantRepository.findAll()
                .stream()
                .map(etudiant -> etudiantMapper.toDto(etudiant, filiereClient.getFiliere(etudiant.getFiliereId())))
                .toList();
    }

    private Etudiant trouverEtudiant(Long id) {
        return etudiantRepository.findById(id)
                .orElseThrow(() -> new EtudiantNotFoundException(id));
    }
}
