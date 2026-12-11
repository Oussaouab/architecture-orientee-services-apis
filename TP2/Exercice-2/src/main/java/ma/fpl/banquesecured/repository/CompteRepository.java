package ma.fpl.banquesecured.repository;

import ma.fpl.banquesecured.entities.Compte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Dépôt Spring Data JPA pour l'entité {@link Compte}.
 */
@Repository
public interface CompteRepository extends JpaRepository<Compte, Long> {
}
