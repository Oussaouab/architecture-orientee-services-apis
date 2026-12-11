package ma.uae.faculte.etudiant.exception;

/**
 * Exception levée lorsqu'un étudiant demandé est introuvable.
 */
public class EtudiantNotFoundException extends RuntimeException {

    public EtudiantNotFoundException(Long id) {
        super("Étudiant introuvable avec l'identifiant : " + id);
    }
}
