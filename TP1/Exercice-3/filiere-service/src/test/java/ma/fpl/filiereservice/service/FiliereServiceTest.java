package ma.fpl.filiereservice.service;

import ma.fpl.filiereservice.dto.RequestFiliereDto;
import ma.fpl.filiereservice.dto.ResponseFiliereDto;
import ma.fpl.filiereservice.entities.Filiere;
import ma.fpl.filiereservice.exception.DuplicateFiliereCodeException;
import ma.fpl.filiereservice.exception.FiliereNotFoundException;
import ma.fpl.filiereservice.mappers.FiliereMapper;
import ma.fpl.filiereservice.repository.FiliereRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FiliereServiceTest {

    @Mock
    private FiliereRepository filiereRepository;

    private FiliereService filiereService;

    @BeforeEach
    void setUp() {
        filiereService = new FiliereService(filiereRepository, new FiliereMapper());
    }

    @Test
    void ajouter_valide_enregistreEtRetourneDto() {
        RequestFiliereDto req = new RequestFiliereDto("DCC", "DevOps et Cloud Computing");
        when(filiereRepository.existsByCodeIgnoreCase("DCC")).thenReturn(false);
        when(filiereRepository.save(any(Filiere.class))).thenReturn(new Filiere(1L, "DCC", "DevOps et Cloud Computing"));

        ResponseFiliereDto res = filiereService.ajouter(req);
        assertEquals(1L, res.getId());
        assertEquals("DCC", res.getCode());
    }

    @Test
    void ajouter_codeExistant_leveDuplicateFiliereCodeException() {
        when(filiereRepository.existsByCodeIgnoreCase("DCC")).thenReturn(true);
        assertThrows(DuplicateFiliereCodeException.class,
                () -> filiereService.ajouter(new RequestFiliereDto("DCC", "DevOps")));
        verify(filiereRepository, never()).save(any());
    }

    @Test
    void afficherParId_inexistant_leveFiliereNotFoundException() {
        when(filiereRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(FiliereNotFoundException.class, () -> filiereService.afficherParId(99L));
    }

    @Test
    void afficherToutes_retourneListe() {
        when(filiereRepository.findAll()).thenReturn(List.of(
                new Filiere(1L, "DCC", "DevOps"),
                new Filiere(2L, "IA", "Intelligence Artificielle")
        ));
        assertEquals(2, filiereService.afficherToutes().size());
    }
}
