package ma.fpl.banquesecured.exception;

/**
 * Exception levée lorsque le solde disponible est inférieur au montant à débiter.
 */
public class SoldeInsuffisantException extends RuntimeException {

    public SoldeInsuffisantException(String message) {
        super(message);
    }
}
