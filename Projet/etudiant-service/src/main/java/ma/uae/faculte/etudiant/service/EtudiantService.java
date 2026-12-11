package ma.uae.faculte.etudiant.service;

import ma.uae.faculte.etudiant.dto.RequestEtudiantDto;
import ma.uae.faculte.etudiant.dto.ResponseEtudiantDto;
import ma.uae.faculte.etudiant.entities.Etudiant;
import ma.uae.faculte.etudiant.entities.FiliereSnapshot;
import ma.uae.faculte.etudiant.exception.DuplicateCneException;
import ma.uae.faculte.etudiant.exception.EtudiantNotFoundException;
import ma.uae.faculte.etudiant.exception.FiliereNotAvailableException;
import ma.uae.faculte.etudiant.mappers.EtudiantMapper;
import ma.uae.faculte.etudiant.repository.EtudiantRepository;
import ma.uae.faculte.etudiant.repository.FiliereSnapshotRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Couche métier de gestion des étudiants, s'appuyant exclusivement sur la projection locale des filières.
 */
@Service
@Transactional(readOnly = true)
public class EtudiantService {

    private final EtudiantRepository etudiantRepository;
    private final FiliereSnapshotRepository snapshotRepository;
    private final EtudiantMapper mapper;

    public EtudiantService(
            EtudiantRepository etudiantRepository,
            FiliereSnapshotRepository snapshotRepository,
            EtudiantMapper mapper) {
        this.etudiantRepository = etudiantRepository;
        this.snapshotRepository = snapshotRepository;
        this.mapper = mapper;
    }

    @Transactional
    public ResponseEtudiantDto creer(RequestEtudiantDto dto) {
        String cne = dto.cne().trim();
        if (etudiantRepository.existsByCneIgnoreCase(cne)) {
            throw new DuplicateCneException(cne);
        }
        FiliereSnapshot activeFiliere = chargerFiliereActive(dto.filiereId());
        Etudiant saved = etudiantRepository.save(mapper.toEntity(dto));
        return mapper.toDto(saved, activeFiliere);
    }

    @Transactional
    public ResponseEtudiantDto modifier(Long id, RequestEtudiantDto dto) {
        Etudiant existing = chargerEtudiant(id);
        String cne = dto.cne().trim();
        if (etudiantRepository.existsByCneIgnoreCaseAndIdNot(cne, id)) {
            throw new DuplicateCneException(cne);
        }
        FiliereSnapshot activeFiliere = chargerFiliereActive(dto.filiereId());
        mapper.updateEntity(existing, dto);
        Etudiant updated = etudiantRepository.save(existing);
        return mapper.toDto(updated, activeFiliere);
    }

    @Transactional
    public void supprimer(Long id) {
        Etudiant existing = chargerEtudiant(id);
        etudiantRepository.delete(existing);
    }

    public ResponseEtudiantDto consulterParId(Long id) {
        Etudiant etudiant = chargerEtudiant(id);
        FiliereSnapshot snapshot = chargerProjection(etudiant.getFiliereId());
        return mapper.toDto(etudiant, snapshot);
    }

    public List<ResponseEtudiantDto> listerTous() {
        List<Etudiant> etudiants = etudiantRepository.findAll();
        if (etudiants.isEmpty()) {
            return List.of();
        }
        Set<Long> filiereIds = etudiants.stream()
                .map(Etudiant::getFiliereId)
                .collect(Collectors.toSet());
        Map<Long, FiliereSnapshot> snapshotsById = snapshotRepository.findAllById(filiereIds).stream()
                .collect(Collectors.toMap(FiliereSnapshot::getId, Function.identity()));

        return etudiants.stream()
                .map(etudiant -> {
                    FiliereSnapshot snapshot = snapshotsById.get(etudiant.getFiliereId());
                    if (snapshot == null) {
                        throw new FiliereNotAvailableException(
                                "Filière non synchronisée dans la projection locale : filiereId=" + etudiant.getFiliereId());
                    }
                    return mapper.toDto(etudiant, snapshot);
                })
                .toList();
    }

    private Etudiant chargerEtudiant(Long id) {
        return etudiantRepository.findById(id)
                .orElseThrow(() -> new EtudiantNotFoundException(id));
    }

    private FiliereSnapshot chargerProjection(Long filiereId) {
        return snapshotRepository.findById(filiereId)
                .orElseThrow(() -> new FiliereNotAvailableException(
                        "Filière non synchronisée : vérifier Kafka (filiereId=" + filiereId + ")."));
    }

    private FiliereSnapshot chargerFiliereActive(Long filiereId) {
        FiliereSnapshot snapshot = chargerProjection(filiereId);
        if (!snapshot.isActive()) {
            throw new FiliereNotAvailableException(
                    "Filière inactive : inscription ou réaffectation interdite (filiereId=" + filiereId + ").");
        }
        return snapshot;
    }
}
