package ma.fpl.banquesecured.exception;

/**
 * Exception levée lorsqu'un montant ou un solde est invalide.
 */
public class MontantInvalideException extends RuntimeException {

    public MontantInvalideException(String message) {
        super(message);
    }
}
