package ma.uae.faculte.etudiant.repository;

import ma.uae.faculte.etudiant.entities.FiliereSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Dépôt Spring Data JPA pour la projection locale des filières.
 */
public interface FiliereSnapshotRepository extends JpaRepository<FiliereSnapshot, Long> {
}
