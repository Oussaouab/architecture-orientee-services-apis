package ma.fpl.etudiantservice.exception;

/**
 * Exception levée lorsque filiere-service est inaccessible (panne réseau, connexion refusée ou délai expiré).
 */
public class ServiceFiliereIndisponibleException extends RuntimeException {

    public ServiceFiliereIndisponibleException(String message, Throwable cause) {
        super(message, cause);
    }
}
