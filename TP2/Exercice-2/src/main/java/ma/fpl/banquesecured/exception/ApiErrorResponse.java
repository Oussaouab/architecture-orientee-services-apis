package ma.fpl.banquesecured.exception;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * Format uniforme des erreurs HTTP retournées par le microservice bancaire sécurisé.
 */
@Schema(name = "ApiErrorResponse", description = "Réponse d'erreur structurée")
public class ApiErrorResponse {

    @Schema(description = "Horodatage UTC")
    private final Instant timestamp;

    @Schema(description = "Code statut HTTP", example = "403")
    private final int status;

    @Schema(description = "Libellé HTTP", example = "Forbidden")
    private final String error;

    @Schema(description = "Message explicatif sûr")
    private final String message;

    @Schema(description = "Chemin de la requête", example = "/api/comptes")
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
