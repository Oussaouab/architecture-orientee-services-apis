package ma.fpl.etudiantservice.exception;

/**
 * Exception levée lorsqu'un CNE existe déjà.
 */
public class DuplicateCneException extends RuntimeException {

    public DuplicateCneException(String cne) {
        super("Un étudiant existe déjà avec le CNE : " + cne);
    }
}
