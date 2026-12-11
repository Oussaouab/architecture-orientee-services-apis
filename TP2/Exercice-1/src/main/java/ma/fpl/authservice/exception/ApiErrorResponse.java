package ma.fpl.authservice.exception;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * Réponse d'erreur JSON uniforme sans trace d'exécution ni donnée sensible.
 */
@Schema(name = "ApiErrorResponse", description = "Structure d'erreur HTTP standardisée")
public class ApiErrorResponse {

    @Schema(description = "Horodatage UTC")
    private final Instant timestamp;

    @Schema(description = "Code statut HTTP", example = "401")
    private final int status;

    @Schema(description = "Libellé HTTP", example = "Unauthorized")
    private final String error;

    @Schema(description = "Message explicatif sûr")
    private final String message;

    @Schema(description = "Chemin de la requête", example = "/api/test/admin")
    private final String path;

    public ApiErrorResponse(Instant timestamp, int status, String error, String message, String path) {
        this.timestamp = timestamp;
        this.status = status;
        this.error = error;
        this.message = message;
        this.path = path;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public String getPath() {
        return path;
    }
}
