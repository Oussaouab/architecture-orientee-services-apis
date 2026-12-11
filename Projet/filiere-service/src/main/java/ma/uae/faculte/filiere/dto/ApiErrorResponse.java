package ma.uae.faculte.filiere.dto;

import java.time.Instant;
import java.util.Map;

/**
 * Format homogène de réponse d'erreur REST.
 */
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> details
) {
    public ApiErrorResponse(Instant timestamp, int status, String error, String message, String path) {
        this(timestamp, status, error, message, path, null);
    }
}
