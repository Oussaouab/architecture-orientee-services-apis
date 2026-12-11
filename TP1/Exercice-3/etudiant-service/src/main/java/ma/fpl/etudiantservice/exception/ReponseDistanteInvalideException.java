package ma.fpl.etudiantservice.exception;

/**
 * Exception levée lorsque filiere-service retourne une réponse invalide ou inexploitable.
 */
public class ReponseDistanteInvalideException extends RuntimeException {

    public ReponseDistanteInvalideException(String message) {
        super(message);
    }

    public ReponseDistanteInvalideException(String message, Throwable cause) {
        super(message, cause);
    }
}
