package ma.uae.faculte.etudiant.event;

import ma.uae.faculte.etudiant.entities.FiliereSnapshot;
import ma.uae.faculte.etudiant.repository.FiliereSnapshotRepository;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * Consommateur Kafka maintenant la projection locale filieres_snapshot dans etudiant_db.
 */
@Component
public class FiliereEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(FiliereEventConsumer.class);

    private final FiliereSnapshotRepository repository;
    private final ObjectMapper objectMapper;

    public FiliereEventConsumer(FiliereSnapshotRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = "${app.kafka.topic.filieres:faculte.filieres.v1}",
            groupId = "${spring.kafka.consumer.group-id:etudiant-filiere-projection}"
    )
    @Transactional
    public void consume(ConsumerRecord<String, String> record) {
        if (record == null) {
            throw new IllegalArgumentException("Enregistrement Kafka nul.");
        }
        processPayload(record.value(), record.partition(), record.offset());
    }

    public void processPayload(String payload, int partition, long offset) {
        if (payload == null || payload.isBlank()) {
            throw new IllegalArgumentException("Message Kafka vide ou nul.");
        }

        FiliereEvent event = objectMapper.readValue(payload, FiliereEvent.class);
        if (event.id() == null || event.id() <= 0) {
            throw new IllegalArgumentException("Identifiant de filière absent ou invalide dans l'événement Kafka.");
        }
        if (event.type() == null || event.type().isBlank()) {
            throw new IllegalArgumentException("Type d'événement absent ou vide pour filiereId=" + event.id());
        }

        switch (event.type()) {
            case "CREATED", "UPDATED" -> {
                if (event.code() == null || event.code().isBlank()
                        || event.libelle() == null || event.libelle().isBlank()) {
                    throw new IllegalArgumentException(
                            "Code ou libellé manquant pour l'événement " + event.type() + " filiereId=" + event.id());
                }
                FiliereSnapshot snapshot = repository.findById(event.id())
                        .orElseGet(FiliereSnapshot::new);
                snapshot.setId(event.id());
                snapshot.setCode(event.code().trim());
                snapshot.setLibelle(event.libelle().trim());
                snapshot.setActive(true);
                repository.save(snapshot);
                log.info("Projection filière actualisée : type={} filiereId={} code={} active=true partition={} offset={}",
                        event.type(), event.id(), snapshot.getCode(), partition, offset);
            }
            case "DELETED" -> repository.findById(event.id()).ifPresentOrElse(snapshot -> {
                snapshot.setActive(false);
                repository.save(snapshot);
                log.info("Projection filière désactivée : type=DELETED filiereId={} code={} active=false partition={} offset={}",
                        event.id(), snapshot.getCode(), partition, offset);
            }, () -> log.warn("Événement DELETED reçu pour filiereId={} absente de filieres_snapshot (partition={} offset={})",
                    event.id(), partition, offset));
            default -> throw new IllegalArgumentException("Type d'événement Kafka inconnu : " + event.type());
        }
    }
}
