package ma.uae.faculte.filiere.event;

import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FiliereEventPublisherTest {

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    private ObjectMapper objectMapper;
    private FiliereEventPublisher publisher;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        publisher = new FiliereEventPublisher(kafkaTemplate, objectMapper, "faculte.filieres.v1");
    }

    @Test
    void shouldSerializeAndPublishCreatedUpdatedDeletedEventsWithFiliereIdKey() throws Exception {
        CompletableFuture<SendResult<String, String>> future = new CompletableFuture<>();
        RecordMetadata metadata = new RecordMetadata(new TopicPartition("faculte.filieres.v1", 0), 0L, 0, 0L, 0, 0);
        future.complete(new SendResult<>(null, metadata));
        when(kafkaTemplate.send(anyString(), anyString(), anyString())).thenReturn(future);

        Instant now = Instant.parse("2026-12-11T14:00:00Z");
        FiliereEvent created = new FiliereEvent("CREATED", 42L, "MDCC", "Master DevOps", now);
        FiliereEvent updated = new FiliereEvent("UPDATED", 42L, "MDCC", "Cloud & DevOps", now.plusSeconds(10));
        FiliereEvent deleted = new FiliereEvent("DELETED", 42L, "MDCC", "Cloud & DevOps", now.plusSeconds(20));

        publisher.onFiliereEvent(created);
        publisher.onFiliereEvent(updated);
        publisher.onFiliereEvent(deleted);

        ArgumentCaptor<String> topicCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> valueCaptor = ArgumentCaptor.forClass(String.class);

        verify(kafkaTemplate, org.mockito.Mockito.times(3))
                .send(topicCaptor.capture(), keyCaptor.capture(), valueCaptor.capture());

        assertThat(topicCaptor.getAllValues()).containsExactly(
                "faculte.filieres.v1", "faculte.filieres.v1", "faculte.filieres.v1");
        assertThat(keyCaptor.getAllValues()).containsExactly("42", "42", "42");

        FiliereEvent deserializedCreated = objectMapper.readValue(valueCaptor.getAllValues().get(0), FiliereEvent.class);
        FiliereEvent deserializedUpdated = objectMapper.readValue(valueCaptor.getAllValues().get(1), FiliereEvent.class);
        FiliereEvent deserializedDeleted = objectMapper.readValue(valueCaptor.getAllValues().get(2), FiliereEvent.class);

        assertThat(deserializedCreated).isEqualTo(created);
        assertThat(deserializedUpdated).isEqualTo(updated);
        assertThat(deserializedDeleted).isEqualTo(deleted);
    }

    @Test
    void shouldHandleKafkaSendFailureGracefullyWithoutThrowing() {
        CompletableFuture<SendResult<String, String>> failedFuture = new CompletableFuture<>();
        failedFuture.completeExceptionally(new RuntimeException("Broker indisponible"));
        when(kafkaTemplate.send(anyString(), anyString(), anyString())).thenReturn(failedFuture);

        FiliereEvent event = new FiliereEvent("CREATED", 99L, "IA", "Intelligence Artificielle", Instant.now());
        publisher.onFiliereEvent(event);

        verify(kafkaTemplate).send(
                org.mockito.ArgumentMatchers.eq("faculte.filieres.v1"),
                org.mockito.ArgumentMatchers.eq("99"),
                anyString()
        );
    }
}
