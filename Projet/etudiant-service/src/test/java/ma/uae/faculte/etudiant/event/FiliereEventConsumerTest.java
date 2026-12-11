package ma.uae.faculte.etudiant.event;

import ma.uae.faculte.etudiant.entities.Etudiant;
import ma.uae.faculte.etudiant.entities.FiliereSnapshot;
import ma.uae.faculte.etudiant.repository.EtudiantRepository;
import ma.uae.faculte.etudiant.repository.FiliereSnapshotRepository;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.core.JacksonException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class FiliereEventConsumerTest {

    @Autowired
    private FiliereEventConsumer consumer;

    @Autowired
    private FiliereSnapshotRepository snapshotRepository;

    @Autowired
    private EtudiantRepository etudiantRepository;

    @BeforeEach
    void setUp() {
        etudiantRepository.deleteAll();
        snapshotRepository.deleteAll();
    }

    @Test
    void shouldDeserializeRealContractAndHandleCreatedUpdatedIdempotentAndDeletedEvents() {
        String createdJson = """
                {"type":"CREATED","id":1,"code":"MDCC-P63","libelle":"Master DevOps & Cloud","occurredAt":"2026-12-11T14:05:14.096604200Z"}
                """;
        consumer.consume(new ConsumerRecord<>("faculte.filieres.v1", 0, 0L, "1", createdJson));

        FiliereSnapshot afterCreate = snapshotRepository.findById(1L).orElseThrow();
        assertThat(afterCreate.getCode()).isEqualTo("MDCC-P63");
        assertThat(afterCreate.getLibelle()).isEqualTo("Master DevOps & Cloud");
        assertThat(afterCreate.isActive()).isTrue();

        // Réexécution immédiate du même événement CREATED : aucune duplication
        consumer.consume(new ConsumerRecord<>("faculte.filieres.v1", 0, 0L, "1", createdJson));
        assertThat(snapshotRepository.count()).isEqualTo(1);

        Etudiant etudiant = etudiantRepository.save(new Etudiant(null, "EL AMRANI", "Ali", "P123456789", 1L));

        String updatedJson = """
                {"type":"UPDATED","id":1,"code":"MDCC-P63","libelle":"Cloud & DevOps Maj","occurredAt":"2026-12-11T14:05:15.410150100Z"}
                """;
        consumer.consume(new ConsumerRecord<>("faculte.filieres.v1", 0, 1L, "1", updatedJson));

        FiliereSnapshot afterUpdate = snapshotRepository.findById(1L).orElseThrow();
        assertThat(afterUpdate.getLibelle()).isEqualTo("Cloud & DevOps Maj");
        assertThat(afterUpdate.isActive()).isTrue();

        String deletedJson = """
                {"type":"DELETED","id":1,"code":"MDCC-P63","libelle":"Cloud & DevOps Maj","occurredAt":"2026-12-11T14:05:16.038699100Z"}
                """;
        consumer.consume(new ConsumerRecord<>("faculte.filieres.v1", 0, 2L, "1", deletedJson));

        FiliereSnapshot afterDelete = snapshotRepository.findById(1L).orElseThrow();
        assertThat(afterDelete.isActive()).isFalse();
        assertThat(afterDelete.getCode()).isEqualTo("MDCC-P63");
        assertThat(afterDelete.getLibelle()).isEqualTo("Cloud & DevOps Maj");
        assertThat(etudiantRepository.findById(etudiant.getId())).isPresent();
    }

    @Test
    void updatedWithoutPriorSnapshotShouldUpsertAndDeletedWithoutPriorSnapshotShouldKeepEmpty() {
        String updatedJson = """
                {"type":"UPDATED","id":10,"code":"IA","libelle":"Intelligence Artificielle","occurredAt":"2026-12-11T14:10:00Z"}
                """;
        consumer.consume(new ConsumerRecord<>("faculte.filieres.v1", 0, 5L, "10", updatedJson));

        FiliereSnapshot upserted = snapshotRepository.findById(10L).orElseThrow();
        assertThat(upserted.isActive()).isTrue();
        assertThat(upserted.getCode()).isEqualTo("IA");

        String deletedUnknownJson = """
                {"type":"DELETED","id":999,"code":"GHOST","libelle":"Inexistante","occurredAt":"2026-12-11T14:11:00Z"}
                """;
        consumer.consume(new ConsumerRecord<>("faculte.filieres.v1", 0, 6L, "999", deletedUnknownJson));
        assertThat(snapshotRepository.findById(999L)).isEmpty();
    }

    @Test
    void invalidPayloadsAndUnknownTypesMustThrowWithoutSwallowing() {
        assertThatThrownBy(() -> consumer.consume(
                new ConsumerRecord<>("faculte.filieres.v1", 0, 7L, "1", "{invalid-json")))
                .isInstanceOf(JacksonException.class);

        assertThatThrownBy(() -> consumer.consume(
                new ConsumerRecord<>("faculte.filieres.v1", 0, 8L, "1", "")))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> consumer.consume(
                new ConsumerRecord<>("faculte.filieres.v1", 0, 9L, "1",
                        "{\"type\":\"UNKNOWN\",\"id\":1,\"code\":\"X\",\"libelle\":\"Y\",\"occurredAt\":\"2026-12-11T14:12:00Z\"}")))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> consumer.consume(
                new ConsumerRecord<>("faculte.filieres.v1", 0, 10L, "1",
                        "{\"type\":\"CREATED\",\"id\":null,\"code\":\"X\",\"libelle\":\"Y\",\"occurredAt\":\"2026-12-11T14:12:00Z\"}")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
