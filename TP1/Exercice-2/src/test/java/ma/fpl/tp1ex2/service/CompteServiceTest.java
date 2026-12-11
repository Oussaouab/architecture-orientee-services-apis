package ma.fpl.tp1ex2.service;

import ma.fpl.tp1ex2.dto.RequestCompteDto;
import ma.fpl.tp1ex2.dto.ResponseCompteDto;
import ma.fpl.tp1ex2.entities.Compte;
import ma.fpl.tp1ex2.exception.CompteNotFoundException;
import ma.fpl.tp1ex2.exception.MontantInvalideException;
import ma.fpl.tp1ex2.exception.SoldeInsuffisantException;
import ma.fpl.tp1ex2.mappers.CompteMapper;
import ma.fpl.tp1ex2.repository.CompteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompteServiceTest {

    @Mock
    private CompteRepository compteRepository;

    private CompteService compteService;

    @BeforeEach
    void setUp() {
        compteService = new CompteService(compteRepository, new CompteMapper());
    }

    @Test
    void ajouterCompte_valide_sauvegardeEtRetourneDto() {
        RequestCompteDto req = new RequestCompteDto("Nadia Alami", "0612345678", new BigDecimal("1000.00"));
        Compte saved = new Compte(1L, "Nadia Alami", "0612345678", new BigDecimal("1000.00"));
        when(compteRepository.save(any(Compte.class))).thenReturn(saved);

        ResponseCompteDto res = compteService.ajouterCompte(req);

        assertEquals(1L, res.getId());
        assertEquals("0612345678", res.getTel());
        assertEquals(0, new BigDecimal("1000.00").compareTo(res.getSolde()));
    }

    @Test
    void ajouterCompte_soldeNegatif_leveMontantInvalide() {
        RequestCompteDto req = new RequestCompteDto("Nadia Alami", "0612345678", new BigDecimal("-10.00"));

        assertThrows(MontantInvalideException.class, () -> compteService.ajouterCompte(req));
        verify(compteRepository, never()).save(any());
    }

    @Test
    void getComptes_retourneListeDtos() {
        when(compteRepository.findAll()).thenReturn(List.of(
                new Compte(1L, "Compte A", "0600000001", new BigDecimal("100.00")),
                new Compte(2L, "Compte B", "0600000002", new BigDecimal("250.50"))
        ));

        List<ResponseCompteDto> comptes = compteService.getComptes();
        assertEquals(2, comptes.size());
        assertEquals("Compte B", comptes.get(1).getNom());
    }

    @Test
    void getCompte_inexistant_leveNotFound() {
        when(compteRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(CompteNotFoundException.class, () -> compteService.getCompte(99L));
    }

    @Test
    void crediter_valide_augmenteSoldeAvecPrecisionExacte() {
        Compte compte = new Compte(1L, "Nadia Alami", "0612345678", new BigDecimal("1000.10"));
        when(compteRepository.findById(1L)).thenReturn(Optional.of(compte));
        when(compteRepository.save(any(Compte.class))).thenAnswer(inv -> inv.getArgument(0));

        ResponseCompteDto res = compteService.crediter(1L, new BigDecimal("500.25"));
        assertEquals(new BigDecimal("1500.35"), res.getSolde());
    }

    @Test
    void crediter_montantNulOuNegatif_leveExceptionSansSauvegarde() {
        assertThrows(MontantInvalideException.class, () -> compteService.crediter(1L, BigDecimal.ZERO));
        assertThrows(MontantInvalideException.class, () -> compteService.crediter(1L, new BigDecimal("-5.00")));
        assertThrows(MontantInvalideException.class, () -> compteService.crediter(1L, new BigDecimal("1.123")));
        verify(compteRepository, never()).save(any());
    }

    @Test
    void debiter_egalAuSolde_rameneSoldeAZero() {
        Compte compte = new Compte(1L, "Nadia Alami", "0612345678", new BigDecimal("300.00"));
        when(compteRepository.findById(1L)).thenReturn(Optional.of(compte));
        when(compteRepository.save(any(Compte.class))).thenAnswer(inv -> inv.getArgument(0));

        ResponseCompteDto res = compteService.debiter(1L, new BigDecimal("300.00"));
        assertEquals(new BigDecimal("0.00"), res.getSolde());
    }

    @Test
    void debiter_soldeInsuffisant_conserveSoldeEtLeveException() {
        Compte compte = new Compte(1L, "Nadia Alami", "0612345678", new BigDecimal("1200.00"));
        when(compteRepository.findById(1L)).thenReturn(Optional.of(compte));

        assertThrows(SoldeInsuffisantException.class, () -> compteService.debiter(1L, new BigDecimal("2000.00")));
        assertEquals(new BigDecimal("1200.00"), compte.getSolde());
        verify(compteRepository, never()).save(any());
    }

    @Test
    void supprimerCompte_inexistant_leveNotFound() {
        when(compteRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(CompteNotFoundException.class, () -> compteService.supprimerCompte(404L));
    }
}
