package ma.fpl.etudiantservice.service;

import ma.fpl.etudiantservice.clients.FiliereClient;
import ma.fpl.etudiantservice.dto.FiliereDto;
import ma.fpl.etudiantservice.dto.RequestEtudiantDto;
import ma.fpl.etudiantservice.dto.ResponseEtudiantDto;
import ma.fpl.etudiantservice.entities.Etudiant;
import ma.fpl.etudiantservice.exception.DuplicateCneException;
import ma.fpl.etudiantservice.exception.EtudiantNotFoundException;
import ma.fpl.etudiantservice.exception.FiliereReferenceeIntrouvableException;
import ma.fpl.etudiantservice.mapper.EtudiantMapper;
import ma.fpl.etudiantservice.repository.EtudiantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EtudiantServiceTest {

    @Mock
    private EtudiantRepository etudiantRepository;

    @Mock
    private FiliereClient filiereClient;

    private EtudiantService etudiantService;

    @BeforeEach
    void setUp() {
        etudiantService = new EtudiantService(etudiantRepository, new EtudiantMapper(), filiereClient);
    }

    @Test
    void ajouter_valide_verifieFiliereEtEnregistreEtudiant() {
        RequestEtudiantDto req = new RequestEtudiantDto("EL AMRANI", "Ali", "P123456789", 1L);
        FiliereDto filiere = new FiliereDto(1L, "DCC", "DevOps et Cloud Computing");
        Etudiant saved = new Etudiant(1L, "EL AMRANI", "Ali", "P123456789", 1L);

        when(etudiantRepository.existsByCneIgnoreCase("P123456789")).thenReturn(false);
        when(filiereClient.getFiliere(1L)).thenReturn(filiere);
        when(etudiantRepository.save(any(Etudiant.class))).thenReturn(saved);

        ResponseEtudiantDto res = etudiantService.ajouter(req);
        assertEquals(1L, res.getId());
        assertNotNull(res.getFiliere());
        assertEquals("DCC", res.getFiliere().getCode());
    }

    @Test
    void ajouter_cneExistant_leveDuplicateCneException() {
        when(etudiantRepository.existsByCneIgnoreCase("P123456789")).thenReturn(true);

        assertThrows(DuplicateCneException.class,
                () -> etudiantService.ajouter(new RequestEtudiantDto("EL AMRANI", "Ali", "P123456789", 1L)));
        verify(etudiantRepository, never()).save(any());
    }

    @Test
    void ajouter_filiereInexistante_neSauvegardePasEtudiant() {
        when(etudiantRepository.existsByCneIgnoreCase("P123456789")).thenReturn(false);
        when(filiereClient.getFiliere(99L))
                .thenThrow(new FiliereReferenceeIntrouvableException("Filière introuvable : 99"));

        assertThrows(FiliereReferenceeIntrouvableException.class,
                () -> etudiantService.ajouter(new RequestEtudiantDto("EL AMRANI", "Ali", "P123456789", 99L)));
        verify(etudiantRepository, never()).save(any());
    }

    @Test
    void modifier_filiereInexistante_neModifiePasEnBase() {
        Etudiant existant = new Etudiant(1L, "EL AMRANI", "Ali", "P123456789", 1L);
        when(etudiantRepository.findById(1L)).thenReturn(Optional.of(existant));
        when(etudiantRepository.existsByCneIgnoreCaseAndIdNot("P123456789", 1L)).thenReturn(false);
        when(filiereClient.getFiliere(999L))
                .thenThrow(new FiliereReferenceeIntrouvableException("Filière introuvable : 999"));

        assertThrows(FiliereReferenceeIntrouvableException.class,
                () -> etudiantService.modifier(1L, new RequestEtudiantDto("EL AMRANI", "Ali", "P123456789", 999L)));
        verify(etudiantRepository, never()).save(any());
    }

    @Test
    void afficherTous_enrichitChaqueEtudiant() {
        when(etudiantRepository.findAll()).thenReturn(List.of(
                new Etudiant(1L, "EL AMRANI", "Ali", "P123456789", 1L)
        ));
        when(filiereClient.getFiliere(1L)).thenReturn(new FiliereDto(1L, "DCC", "DevOps et Cloud Computing"));

        List<ResponseEtudiantDto> list = etudiantService.afficherTous();
        assertEquals(1, list.size());
        assertEquals("DevOps et Cloud Computing", list.get(0).getFiliere().getLibelle());
    }

    @Test
    void afficherParId_inexistant_leveEtudiantNotFoundException() {
        when(etudiantRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(EtudiantNotFoundException.class, () -> etudiantService.afficherParId(404L));
    }
}
