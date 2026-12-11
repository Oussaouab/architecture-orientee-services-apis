package ma.fpl.banquesecured.exception;

/**
 * Exception levée lorsqu'un compte bancaire demandé est introuvable.
 */
public class CompteNotFoundException extends RuntimeException {

    public CompteNotFoundException(Long id) {
        super("Compte introuvable pour l'identifiant : " + id);
    }
}
