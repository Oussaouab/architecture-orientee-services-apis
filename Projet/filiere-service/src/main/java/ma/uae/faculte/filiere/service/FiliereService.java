package ma.uae.faculte.filiere.service;

import ma.uae.faculte.filiere.dto.RequestFiliereDto;
import ma.uae.faculte.filiere.dto.ResponseFiliereDto;
import ma.uae.faculte.filiere.entities.Filiere;
import ma.uae.faculte.filiere.event.FiliereEvent;
import ma.uae.faculte.filiere.exception.DuplicateFiliereCodeException;
import ma.uae.faculte.filiere.exception.FiliereNotFoundException;
import ma.uae.faculte.filiere.mappers.FiliereMapper;
import ma.uae.faculte.filiere.repository.FiliereRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Couche métier des filières universitaires avec émission d'événements Spring après persistance.
 */
@Service
@Transactional(readOnly = true)
public class FiliereService {

    private final FiliereRepository repository;
    private final FiliereMapper mapper;
    private final ApplicationEventPublisher eventPublisher;

    public FiliereService(
            FiliereRepository repository,
            FiliereMapper mapper,
            ApplicationEventPublisher eventPublisher) {
        this.repository = repository;
        this.mapper = mapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public ResponseFiliereDto creer(RequestFiliereDto dto) {
        String code = dto.code().trim();
        if (repository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateFiliereCodeException(code);
        }
        Filiere saved = repository.save(mapper.toEntity(dto));
        eventPublisher.publishEvent(new FiliereEvent(
                "CREATED",
                saved.getId(),
                saved.getCode(),
                saved.getLibelle(),
                Instant.now()
        ));
        return mapper.toDto(saved);
    }

    @Transactional
    public ResponseFiliereDto modifier(Long id, RequestFiliereDto dto) {
        Filiere existing = chargerParId(id);
        String code = dto.code().trim();
        if (repository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new DuplicateFiliereCodeException(code);
        }
        mapper.updateEntity(existing, dto);
        Filiere updated = repository.save(existing);
        eventPublisher.publishEvent(new FiliereEvent(
                "UPDATED",
                updated.getId(),
                updated.getCode(),
                updated.getLibelle(),
                Instant.now()
        ));
        return mapper.toDto(updated);
    }

    @Transactional
    public void supprimer(Long id) {
        Filiere existing = chargerParId(id);
        FiliereEvent deletedEvent = new FiliereEvent(
                "DELETED",
                existing.getId(),
                existing.getCode(),
                existing.getLibelle(),
                Instant.now()
        );
        repository.delete(existing);
        repository.flush();
        eventPublisher.publishEvent(deletedEvent);
    }

    public ResponseFiliereDto consulterParId(Long id) {
        return mapper.toDto(chargerParId(id));
    }

    public List<ResponseFiliereDto> listerToutes() {
        return repository.findAll().stream()
                .map(mapper::toDto)
                .toList();
    }

    private Filiere chargerParId(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new FiliereNotFoundException(id));
    }
}
