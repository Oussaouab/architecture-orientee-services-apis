package ma.fpl.etudiantservice.exception;

/**
 * Exception levée lorsque la filière associée est introuvable (inscription invalide ou filière supprimée).
 */
public class FiliereReferenceeIntrouvableException extends RuntimeException {

    public FiliereReferenceeIntrouvableException(String message) {
        super(message);
    }
}
