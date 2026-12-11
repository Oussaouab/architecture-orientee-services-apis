package ma.uae.faculte.etudiant.service;

import ma.uae.faculte.etudiant.dto.RequestEtudiantDto;
import ma.uae.faculte.etudiant.dto.ResponseEtudiantDto;
import ma.uae.faculte.etudiant.entities.FiliereSnapshot;
import ma.uae.faculte.etudiant.exception.DuplicateCneException;
import ma.uae.faculte.etudiant.exception.EtudiantNotFoundException;
import ma.uae.faculte.etudiant.exception.FiliereNotAvailableException;
import ma.uae.faculte.etudiant.repository.EtudiantRepository;
import ma.uae.faculte.etudiant.repository.FiliereSnapshotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class EtudiantServiceTest {

    @Autowired
    private EtudiantService etudiantService;

    @Autowired
    private EtudiantRepository etudiantRepository;

    @Autowired
    private FiliereSnapshotRepository snapshotRepository;

    @BeforeEach
    void setUp() {
        etudiantRepository.deleteAll();
        snapshotRepository.deleteAll();
    }

    @Test
    void crudEnrichmentAndHistoricalConsultationAfterFiliereDeactivation() {
        snapshotRepository.save(new FiliereSnapshot(1L, "DCC", "DevOps et Cloud Computing", true));
        snapshotRepository.save(new FiliereSnapshot(2L, "OLD", "Ancienne Filière", false));

        ResponseEtudiantDto created = etudiantService.creer(
                new RequestEtudiantDto("  EL AMRANI ", " Ali ", " P123456789 ", 1L));
        assertThat(created.id()).isNotNull();
        assertThat(created.nom()).isEqualTo("EL AMRANI");
        assertThat(created.prenom()).isEqualTo("Ali");
        assertThat(created.cne()).isEqualTo("P123456789");
        assertThat(created.filiere().code()).isEqualTo("DCC");
        assertThat(created.filiere().active()).isTrue();

        ResponseEtudiantDto found = etudiantService.consulterParId(created.id());
        assertThat(found).isEqualTo(created);

        List<ResponseEtudiantDto> all = etudiantService.listerTous();
        assertThat(all).containsExactly(created);

        // Doublon CNE (insensible à la casse)
        assertThatThrownBy(() -> etudiantService.creer(
                new RequestEtudiantDto("BENALI", "Sara", "p123456789", 1L)))
                .isInstanceOf(DuplicateCneException.class);

        // Filière absente ou inactive refusée, sans modifier les données existantes
        assertThatThrownBy(() -> etudiantService.creer(
                new RequestEtudiantDto("BENALI", "Sara", "P999999999", 99L)))
                .isInstanceOf(FiliereNotAvailableException.class);
        assertThatThrownBy(() -> etudiantService.modifier(created.id(),
                new RequestEtudiantDto("MODIF", "Refusé", "P123456789", 2L)))
                .isInstanceOf(FiliereNotAvailableException.class);

        ResponseEtudiantDto unchanged = etudiantService.consulterParId(created.id());
        assertThat(unchanged.nom()).isEqualTo("EL AMRANI");
        assertThat(unchanged.filiere().id()).isEqualTo(1L);

        // Désactivation de la filière 1 : l'historique reste consultable
        FiliereSnapshot snapshot = snapshotRepository.findById(1L).orElseThrow();
        snapshot.setActive(false);
        snapshotRepository.save(snapshot);

        ResponseEtudiantDto historical = etudiantService.consulterParId(created.id());
        assertThat(historical.filiere().active()).isFalse();
        assertThat(historical.filiere().code()).isEqualTo("DCC");

        etudiantService.supprimer(created.id());
        assertThatThrownBy(() -> etudiantService.consulterParId(created.id()))
                .isInstanceOf(EtudiantNotFoundException.class);
    }
}
