package ma.uae.faculte.filiere.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

/**
 * Producteur Kafka publiant les événements Filière uniquement après commit effectif de la transaction MySQL.
 */
@Component
public class FiliereEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(FiliereEventPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topicName;

    public FiliereEventPublisher(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper,
            @Value("${app.kafka.topic.filieres:faculte.filieres.v1}") String topicName) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topicName = topicName;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onFiliereEvent(FiliereEvent event) {
        String key = String.valueOf(event.id());
        String payload = objectMapper.writeValueAsString(event);
        kafkaTemplate.send(topicName, key, payload).whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Échec de publication Kafka de l'événement {} pour filiereId={} sur {}",
                        event.type(), event.id(), topicName, ex);
            } else if (result != null) {
                log.info("Événement {} publié sur {} partition={} offset={} key={}",
                        event.type(),
                        topicName,
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset(),
                        key);
            }
        });
    }
}
