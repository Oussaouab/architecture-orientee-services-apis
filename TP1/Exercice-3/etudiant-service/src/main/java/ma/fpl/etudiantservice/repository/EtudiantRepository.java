package ma.fpl.etudiantservice.repository;

import ma.fpl.etudiantservice.entities.Etudiant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Dépôt JPA pour les étudiants.
 */
@Repository
public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {

    boolean existsByCneIgnoreCase(String cne);

    boolean existsByCneIgnoreCaseAndIdNot(String cne, Long id);
}
