package ma.fpl.tp1ex2.repository;

import ma.fpl.tp1ex2.entities.Compte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Dépôt Spring Data JPA pour l'entité {@link Compte}.
 */
@Repository
public interface CompteRepository extends JpaRepository<Compte, Long> {
}
