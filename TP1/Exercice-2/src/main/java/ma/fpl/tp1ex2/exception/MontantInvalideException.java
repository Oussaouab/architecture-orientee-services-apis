package ma.fpl.tp1ex2.exception;

/**
 * Exception levée lorsqu'un montant ou un solde est nul, négatif ou d'une précision invalide.
 */
public class MontantInvalideException extends RuntimeException {

    public MontantInvalideException(String message) {
        super(message);
    }
}
