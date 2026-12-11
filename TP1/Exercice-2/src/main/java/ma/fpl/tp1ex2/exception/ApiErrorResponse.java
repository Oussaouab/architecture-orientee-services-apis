package ma.fpl.tp1ex2.exception;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * Format uniforme des réponses d'erreur retournées par l'API.
 */
@Schema(name = "ApiErrorResponse", description = "Détail structuré d'une erreur HTTP retournée par l'API")
public class ApiErrorResponse {

    @Schema(description = "Horodatage UTC de l'erreur", example = "2026-12-11T02:45:00Z")
    private final Instant timestamp;

    @Schema(description = "Code HTTP", example = "400")
    private final int status;

    @Schema(description = "Libellé de l'erreur HTTP", example = "Bad Request")
    private final String error;

    @Schema(description = "Message explicatif", example = "Le montant doit être strictement positif.")
    private final String message;

    @Schema(description = "Chemin de la requête", example = "/api/comptes/1/debit")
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
