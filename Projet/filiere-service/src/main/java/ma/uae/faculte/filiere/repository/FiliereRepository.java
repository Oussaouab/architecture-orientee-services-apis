package ma.uae.faculte.filiere.repository;

import ma.uae.faculte.filiere.entities.Filiere;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Dépôt Spring Data JPA pour les filières.
 */
public interface FiliereRepository extends JpaRepository<Filiere, Long> {

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
}
