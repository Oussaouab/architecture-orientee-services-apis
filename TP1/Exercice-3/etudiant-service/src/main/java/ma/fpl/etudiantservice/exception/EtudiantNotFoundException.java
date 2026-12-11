package ma.fpl.etudiantservice.exception;

/**
 * Exception levée lorsqu'un étudiant est introuvable.
 */
public class EtudiantNotFoundException extends RuntimeException {

    public EtudiantNotFoundException(Long id) {
        super("Étudiant introuvable pour l'identifiant : " + id);
    }
}
