package ma.fpl.authservice.exception;

/**
 * Exception levée lorsqu'un jeton JWT est invalide, expiré, falsifié ou de type incorrect.
 */
public class InvalidTokenException extends RuntimeException {

    public InvalidTokenException(String message) {
        super(message);
    }

    public InvalidTokenException(String message, Throwable cause) {
        super(message, cause);
    }
}
