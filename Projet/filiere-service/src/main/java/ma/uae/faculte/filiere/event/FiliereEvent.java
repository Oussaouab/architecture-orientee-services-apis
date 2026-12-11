package ma.uae.faculte.filiere.event;

import java.time.Instant;

/**
 * Événement métier publié vers Kafka après validation SQL d'une filière (CREATED, UPDATED, DELETED).
 */
public record FiliereEvent(
        String type,
        Long id,
        String code,
        String libelle,
        Instant occurredAt
) {
}
