package ma.uae.faculte.filiere.exception;

/**
 * Exception levée lorsque le code d'une filière existe déjà.
 */
public class DuplicateFiliereCodeException extends RuntimeException {

    public DuplicateFiliereCodeException(String code) {
        super("Une filière existe déjà avec le code : " + code);
    }
}
