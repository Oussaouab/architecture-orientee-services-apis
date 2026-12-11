package ma.uae.faculte.etudiant.event;

import java.time.Instant;

/**
 * Contrat JSON d'événement Filière reçu depuis Kafka, sans dépendance de compilation envers filiere-service.
 */
public record FiliereEvent(
        String type,
        Long id,
        String code,
        String libelle,
        Instant occurredAt
) {
}
