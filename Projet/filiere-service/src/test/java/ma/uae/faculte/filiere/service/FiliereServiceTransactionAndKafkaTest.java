package ma.uae.faculte.filiere.service;

import ma.uae.faculte.filiere.dto.RequestFiliereDto;
import ma.uae.faculte.filiere.dto.ResponseFiliereDto;
import ma.uae.faculte.filiere.event.FiliereEvent;
import ma.uae.faculte.filiere.exception.DuplicateFiliereCodeException;
import ma.uae.faculte.filiere.exception.FiliereNotFoundException;
import ma.uae.faculte.filiere.repository.FiliereRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@SpringBootTest
class FiliereServiceTransactionAndKafkaTest {

    @Autowired
    private FiliereService filiereService;

    @Autowired
    private FiliereRepository filiereRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private KafkaTemplate<String, String> kafkaTemplate;

    @BeforeEach
    void setUp() {
        filiereRepository.deleteAll();
        clearInvocations(kafkaTemplate);
        CompletableFuture<SendResult<String, String>> okFuture = CompletableFuture.completedFuture(null);
        when(kafkaTemplate.send(anyString(), anyString(), anyString())).thenReturn(okFuture);
    }

    @Test
    void crudOperationsShouldPersistAndPublishAfterCommitInOrder() throws Exception {
        ResponseFiliereDto created = filiereService.creer(new RequestFiliereDto("  MDCC ", " Master DevOps "));
        assertThat(created.id()).isNotNull();
        assertThat(created.code()).isEqualTo("MDCC");
        assertThat(created.libelle()).isEqualTo("Master DevOps");

        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate).send(
                org.mockito.ArgumentMatchers.eq("faculte.filieres.v1"),
                keyCaptor.capture(),
                payloadCaptor.capture()
        );
        assertThat(keyCaptor.getValue()).isEqualTo(String.valueOf(created.id()));
        FiliereEvent createdEvent = objectMapper.readValue(payloadCaptor.getValue(), FiliereEvent.class);
        assertThat(createdEvent.type()).isEqualTo("CREATED");
        assertThat(createdEvent.id()).isEqualTo(created.id());
        assertThat(createdEvent.code()).isEqualTo("MDCC");
        assertThat(createdEvent.libelle()).isEqualTo("Master DevOps");
        assertThat(createdEvent.occurredAt()).isNotNull();

        clearInvocations(kafkaTemplate);
        ResponseFiliereDto found = filiereService.consulterParId(created.id());
        assertThat(found).isEqualTo(created);
        List<ResponseFiliereDto> all = filiereService.listerToutes();
        assertThat(all).containsExactly(created);
        verifyNoInteractions(kafkaTemplate);

        ResponseFiliereDto updated = filiereService.modifier(created.id(), new RequestFiliereDto("MDCC", "Cloud & DevOps"));
        assertThat(updated.libelle()).isEqualTo("Cloud & DevOps");
        verify(kafkaTemplate).send(
                org.mockito.ArgumentMatchers.eq("faculte.filieres.v1"),
                org.mockito.ArgumentMatchers.eq(String.valueOf(created.id())),
                payloadCaptor.capture()
        );
        FiliereEvent updatedEvent = objectMapper.readValue(payloadCaptor.getValue(), FiliereEvent.class);
        assertThat(updatedEvent.type()).isEqualTo("UPDATED");
        assertThat(updatedEvent.libelle()).isEqualTo("Cloud & DevOps");

        clearInvocations(kafkaTemplate);
        filiereService.supprimer(created.id());
        verify(kafkaTemplate).send(
                org.mockito.ArgumentMatchers.eq("faculte.filieres.v1"),
                org.mockito.ArgumentMatchers.eq(String.valueOf(created.id())),
                payloadCaptor.capture()
        );
        FiliereEvent deletedEvent = objectMapper.readValue(payloadCaptor.getValue(), FiliereEvent.class);
        assertThat(deletedEvent.type()).isEqualTo("DELETED");
        assertThat(deletedEvent.id()).isEqualTo(created.id());
        assertThat(deletedEvent.code()).isEqualTo("MDCC");
        assertThat(deletedEvent.libelle()).isEqualTo("Cloud & DevOps");
        assertThat(filiereRepository.findById(created.id())).isEmpty();
    }

    @Test
    void duplicateCodeAndNotFoundShouldThrowAndNotPublishKafkaEvents() {
        filiereService.creer(new RequestFiliereDto("GL", "Génie Logiciel"));
        clearInvocations(kafkaTemplate);

        assertThatThrownBy(() -> filiereService.creer(new RequestFiliereDto("gl", "Doublon")))
                .isInstanceOf(DuplicateFiliereCodeException.class);
        assertThatThrownBy(() -> filiereService.consulterParId(99999L))
                .isInstanceOf(FiliereNotFoundException.class);
        assertThatThrownBy(() -> filiereService.supprimer(99999L))
                .isInstanceOf(FiliereNotFoundException.class);

        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    void rollbackShouldPreventKafkaPublication() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.executeWithoutResult(status -> {
            filiereService.creer(new RequestFiliereDto("ROLLBACK_TEST", "Filière annulée"));
            status.setRollbackOnly();
        });

        assertThat(filiereRepository.existsByCodeIgnoreCase("ROLLBACK_TEST")).isFalse();
        verifyNoInteractions(kafkaTemplate);
    }
}
