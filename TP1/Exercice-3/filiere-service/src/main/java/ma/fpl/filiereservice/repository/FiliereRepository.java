package ma.fpl.filiereservice.repository;

import ma.fpl.filiereservice.entities.Filiere;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Dépôt JPA pour les filières.
 */
@Repository
public interface FiliereRepository extends JpaRepository<Filiere, Long> {

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
}
