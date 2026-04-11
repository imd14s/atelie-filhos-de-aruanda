package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.event.EmailCreatedEvent;
import com.atelie.ecommerce.domain.marketing.gateway.EmailQueueGateway;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
public class EmailSystemDDTTest {

    @Autowired
    private EmailQueueService emailQueueService;

    @Autowired
    private EmailEventListener emailEventListener;

    @MockBean
    private EmailQueueGateway emailQueueGateway;

    @MockBean
    private EmailService emailService;

    @MockBean
    private TaskScheduler taskScheduler;

    @ParameterizedTest
    @MethodSource("provideEmailScenarios")
    @DisplayName("DDT: Validação de Fluxo de Envio e Re-tentativa (Zero-Polling)")
    void testEmailDeliveryFlow(EmailScenario scenario) throws Exception {
        // GIVEN
        UUID emailId = UUID.randomUUID();
        EmailQueue email = EmailQueue.builder()
                .id(emailId)
                .recipient("test@example.com")
                .subject("Test")
                .status(EmailQueue.EmailStatus.PENDING)
                .priority(scenario.priority)
                .retryCount(scenario.initialRetryCount)
                .build();

        when(emailQueueGateway.findById(emailId)).thenReturn(Optional.of(email));
        
        if (scenario.shouldFail) {
            doThrow(new RuntimeException("SMTP Error")).when(emailService).sendEmail(any());
        }

        // WHEN
        emailEventListener.processDelivery(emailId);

        // THEN
        if (scenario.shouldFail) {
            if (scenario.initialRetryCount >= 2) {
                assertEquals(EmailQueue.EmailStatus.FAILED, email.getStatus());
                verify(taskScheduler, never()).schedule(any(Runnable.class), any(Instant.class));
            } else {
                assertEquals(EmailQueue.EmailStatus.PENDING, email.getStatus());
                verify(taskScheduler, times(1)).schedule(any(Runnable.class), any(Instant.class));
            }
        } else {
            assertEquals(EmailQueue.EmailStatus.SENT, email.getStatus());
            verify(emailService, times(1)).sendEmail(any());
        }
    }

    private static Stream<EmailScenario> provideEmailScenarios() {
        return Stream.of(
            new EmailScenario(EmailQueue.EmailPriority.HIGH, 0, false, "Sucesso imediato (Alta Prioridade)"),
            new EmailScenario(EmailQueue.EmailPriority.LOW, 0, false, "Sucesso imediato (Baixa Prioridade)"),
            new EmailScenario(EmailQueue.EmailPriority.HIGH, 0, true, "Falha inicial -> Agendamento de Retry 1"),
            new EmailScenario(EmailQueue.EmailPriority.HIGH, 1, true, "Falha no Retry 1 -> Agendamento de Retry 2"),
            new EmailScenario(EmailQueue.EmailPriority.HIGH, 2, true, "Falha no Retry 2 -> Status FAILED (Limite atingido)")
        );
    }

    record EmailScenario(
        EmailQueue.EmailPriority priority,
        int initialRetryCount,
        boolean shouldFail,
        String description
    ) {}

    @Test
    @DisplayName("Security/Integrity: Prevenção de duplicidade no re-envio")
    void testAvoidDuplicateSending() throws Exception {
        UUID emailId = UUID.randomUUID();
        EmailQueue email = EmailQueue.builder()
                .id(emailId)
                .status(EmailQueue.EmailStatus.SENT) // Já enviado
                .build();

        when(emailQueueGateway.findById(emailId)).thenReturn(Optional.of(email));

        emailEventListener.processDelivery(emailId);

        verify(emailService, never()).sendEmail(any());
    }
}
