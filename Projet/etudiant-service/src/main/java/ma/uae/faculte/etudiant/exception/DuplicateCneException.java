package ma.uae.faculte.etudiant.exception;

/**
 * Exception levée lorsqu'un CNE est déjà attribué à un autre étudiant.
 */
public class DuplicateCneException extends RuntimeException {

    public DuplicateCneException(String cne) {
        super("Un étudiant existe déjà avec le CNE : " + cne);
    }
}
