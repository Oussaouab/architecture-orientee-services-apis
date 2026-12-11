package ma.uae.faculte.filiere.exception;

/**
 * Exception levée lorsqu'une filière demandée est introuvable.
 */
public class FiliereNotFoundException extends RuntimeException {

    public FiliereNotFoundException(Long id) {
        super("Filière introuvable avec l'identifiant : " + id);
    }
}
