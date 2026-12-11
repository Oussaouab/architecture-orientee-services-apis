package ma.fpl.tp1ex2.exception;

/**
 * Exception levée lorsqu'un compte bancaire demandé n'existe pas.
 */
public class CompteNotFoundException extends RuntimeException {

    public CompteNotFoundException(Long id) {
        super("Compte introuvable pour l'identifiant : " + id);
    }
}
