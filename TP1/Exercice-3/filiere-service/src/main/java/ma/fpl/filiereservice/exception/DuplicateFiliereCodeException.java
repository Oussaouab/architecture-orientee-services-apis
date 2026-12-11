package ma.fpl.filiereservice.exception;

/**
 * Exception levée lorsqu'un code de filière existe déjà.
 */
public class DuplicateFiliereCodeException extends RuntimeException {

    public DuplicateFiliereCodeException(String code) {
        super("Une filière existe déjà avec le code : " + code);
    }
}
