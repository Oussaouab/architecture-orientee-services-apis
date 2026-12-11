package ma.fpl.filiereservice.exception;

/**
 * Exception levée lorsqu'une filière est introuvable.
 */
public class FiliereNotFoundException extends RuntimeException {

    public FiliereNotFoundException(Long id) {
        super("Filière introuvable pour l'identifiant : " + id);
    }
}
