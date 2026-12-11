package ma.fpl.tp1ex2.service;

import ma.fpl.tp1ex2.dto.RequestCompteDto;
import ma.fpl.tp1ex2.dto.ResponseCompteDto;
import ma.fpl.tp1ex2.entities.Compte;
import ma.fpl.tp1ex2.exception.CompteNotFoundException;
import ma.fpl.tp1ex2.exception.MontantInvalideException;
import ma.fpl.tp1ex2.exception.SoldeInsuffisantException;
import ma.fpl.tp1ex2.mappers.CompteMapper;
import ma.fpl.tp1ex2.repository.CompteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Service métier gérant les comptes bancaires et les règles monétaires.
 * <p>
 * Règles monétaires retenues :
 * - Les montants et soldes utilisent {@link BigDecimal} avec une précision maximale de 2 décimales
 *   et stockage normalisé à l'échelle 2 ({@code precision = 19, scale = 2}).
 * - Le solde d'un compte doit être supérieur ou égal à {@code 0.00}.
 * - Tout montant de crédit ou de débit doit être strictement supérieur à {@code 0.00}.
 */
@Service
@Transactional(readOnly = true)
public class CompteService {

    private static final int MAX_SCALE = 2;

    private final CompteRepository compteRepository;
    private final CompteMapper mapper;

    public CompteService(CompteRepository compteRepository, CompteMapper mapper) {
        this.compteRepository = compteRepository;
        this.mapper = mapper;
    }

    @Transactional
    public ResponseCompteDto ajouterCompte(RequestCompteDto dto) {
        if (dto == null) {
            throw new MontantInvalideException("Les données du compte sont obligatoires.");
        }
        validerSolde(dto.getSolde());
        Compte saved = compteRepository.save(mapper.toEntity(dto));
        return mapper.toDto(saved);
    }

    @Transactional
    public ResponseCompteDto modifierCompte(Long id, RequestCompteDto dto) {
        if (dto == null) {
            throw new MontantInvalideException("Les données du compte sont obligatoires.");
        }
        validerSolde(dto.getSolde());
        Compte compte = findCompteOrThrow(id);
        mapper.updateEntity(compte, dto);
        Compte saved = compteRepository.save(compte);
        return mapper.toDto(saved);
    }

    @Transactional
    public void supprimerCompte(Long id) {
        Compte compte = findCompteOrThrow(id);
        compteRepository.delete(compte);
    }

    public List<ResponseCompteDto> getComptes() {
        return compteRepository.findAll()
                .stream()
                .map(mapper::toDto)
                .toList();
    }

    public ResponseCompteDto getCompte(Long id) {
        return mapper.toDto(findCompteOrThrow(id));
    }

    @Transactional
    public ResponseCompteDto crediter(Long id, BigDecimal montant) {
        BigDecimal montantNormalise = validerEtNormaliserOperation(montant);
        Compte compte = findCompteOrThrow(id);
        compte.setSolde(compte.getSolde().add(montantNormalise).setScale(MAX_SCALE, RoundingMode.UNNECESSARY));
        Compte saved = compteRepository.save(compte);
        return mapper.toDto(saved);
    }

    @Transactional
    public ResponseCompteDto debiter(Long id, BigDecimal montant) {
        BigDecimal montantNormalise = validerEtNormaliserOperation(montant);
        Compte compte = findCompteOrThrow(id);
        if (compte.getSolde().compareTo(montantNormalise) < 0) {
            throw new SoldeInsuffisantException(
                    "Solde insuffisant : disponible=" + compte.getSolde().toPlainString()
                            + ", demandé=" + montantNormalise.toPlainString()
            );
        }
        compte.setSolde(compte.getSolde().subtract(montantNormalise).setScale(MAX_SCALE, RoundingMode.UNNECESSARY));
        Compte saved = compteRepository.save(compte);
        return mapper.toDto(saved);
    }

    public BigDecimal solde(Long id) {
        return findCompteOrThrow(id).getSolde().setScale(MAX_SCALE, RoundingMode.UNNECESSARY);
    }

    private Compte findCompteOrThrow(Long id) {
        return compteRepository.findById(id)
                .orElseThrow(() -> new CompteNotFoundException(id));
    }

    private void validerSolde(BigDecimal solde) {
        if (solde == null) {
            throw new MontantInvalideException("Le solde est obligatoire.");
        }
        if (solde.compareTo(BigDecimal.ZERO) < 0) {
            throw new MontantInvalideException("Le solde ne peut pas être négatif.");
        }
        verifierEchelleMonetaire(solde);
    }

    private BigDecimal validerEtNormaliserOperation(BigDecimal montant) {
        if (montant == null) {
            throw new MontantInvalideException("Le montant de l'opération est obligatoire.");
        }
        if (montant.compareTo(BigDecimal.ZERO) <= 0) {
            throw new MontantInvalideException("Le montant de l'opération doit être strictement positif.");
        }
        verifierEchelleMonetaire(montant);
        return montant.setScale(MAX_SCALE, RoundingMode.UNNECESSARY);
    }

    private void verifierEchelleMonetaire(BigDecimal valeur) {
        BigDecimal stripped = valeur.stripTrailingZeros();
        if (stripped.scale() > MAX_SCALE) {
            throw new MontantInvalideException("Le montant ne doit pas comporter plus de 2 décimales.");
        }
    }
}
