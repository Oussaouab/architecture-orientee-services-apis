package ma.uae.faculte.etudiant.exception;

/**
 * Exception levée lorsqu'une filière est absente de la projection locale ou inactive (HTTP 409).
 */
public class FiliereNotAvailableException extends RuntimeException {

    public FiliereNotAvailableException(String message) {
        super(message);
    }
}
