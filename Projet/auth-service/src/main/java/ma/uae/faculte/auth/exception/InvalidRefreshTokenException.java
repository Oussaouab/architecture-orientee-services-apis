package ma.uae.faculte.auth.exception;

/**
 * Exception levée lorsqu'un Refresh Token est expiré, altéré, de mauvais type ou lié à un utilisateur introuvable.
 */
public class InvalidRefreshTokenException extends RuntimeException {

    public InvalidRefreshTokenException(String message) {
        super(message);
    }

    public InvalidRefreshTokenException(String message, Throwable cause) {
        super(message, cause);
    }
}
