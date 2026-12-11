package ma.uae.faculte.etudiant.repository;

import ma.uae.faculte.etudiant.entities.Etudiant;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Dépôt Spring Data JPA pour les étudiants.
 */
public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {

    boolean existsByCneIgnoreCase(String cne);

    boolean existsByCneIgnoreCaseAndIdNot(String cne, Long id);
}
