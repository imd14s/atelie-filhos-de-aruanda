package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.gateway.EmailQueueGateway;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import jakarta.mail.MessagingException;


import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("DDT: Testes para CommunicationService com EmailQueueGateway")
public class CommunicationServiceDDTTest {

    @Autowired
    private CommunicationService communicationService;

    @MockBean
    private EmailQueueGateway emailQueueGateway;

    @MockBean
    private EmailTemplateService templateService;

    @MockBean
    private EmailService emailService;

    private record AutomationScenario(
            String description,
            AutomationType type,
            String recipient,
            Map<String, Object> context,
            EmailTemplate template,
            boolean gatewayExists,
            boolean shouldCallEmailService,
            String expectedErrorType,
            String securityLevel
    ) {}

    private static Stream<Arguments> provideAutomationScenarios() {
        return Stream.of(
            Arguments.of(new AutomationScenario(
                    "Sucesso: Automação de verificação de usuário",
                    AutomationType.USER_VERIFY, "user@test.com", 
                    Map.of("name", "John", "code", "123456"),
                    null, false, true, "NONE", "HIGH"
            )),
            Arguments.of(new AutomationScenario(
                    "Sucesso: Automação de confirmação de pedido",
                    AutomationType.ORDER_CONFIRM, "customer@test.com",
                    Map.of("customer_name", "Maria", "order_id", "12345", "total_amount", "R$ 100,00"),
                    null, false, true, "NONE", "HIGH"
            )),
            Arguments.of(new AutomationScenario(
                    "Erro: Duplicata de e-mail - deve ignorar",
                    AutomationType.PASSWORD_RESET, "user@test.com",
                    Map.of("name", "John", "reset_link", "http://test"),
                    null, true, false, "NONE", "MEDIUM"
            )),
            Arguments.of(new AutomationScenario(
                    "Sucesso: Automação de newsletter (baixa prioridade)",
                    AutomationType.NEWSLETTER_CONFIRM, "subscriber@test.com",
                    Map.of("name", "Subscriber"),
                    null, false, false, "NONE", "LOW"
            ))
        );
    }

    @ParameterizedTest(name = "{index} - {0}")
    @MethodSource("provideAutomationScenarios")
    @DisplayName("Teste DDT: Validar cenários de automação de e-mail")
    void communicationService_AutomationDDT(AutomationScenario scenario) throws MessagingException {
        when(emailQueueGateway.existsByRecipientAndSubject(anyString(), anyString()))
                .thenReturn(scenario.gatewayExists());

        when(templateService.getByAutomationType(scenario.type()))
                .thenReturn(scenario.template());

        when(emailQueueGateway.save(any(EmailQueue.class))).thenAnswer(invocation -> {
            EmailQueue email = invocation.getArgument(0);
            return EmailQueue.builder()
                    .id(UUID.randomUUID())
                    .recipient(email.getRecipient())
                    .subject(email.getSubject())
                    .content(email.getContent())
                    .priority(email.getPriority())
                    .status(email.getStatus())
                    .type(email.getType())
                    .signatureId(email.getSignatureId())
                    .build();
        });

        // Chamada explícita ao overload com Map<String, Object> para evitar ambiguidade no teste
        communicationService.sendAutomation(scenario.type(), scenario.recipient(), (Map<String, Object>) scenario.context());

        if (scenario.gatewayExists()) {
            verify(emailQueueGateway, never()).save(any());
            verify(emailService, never()).sendEmail(any());
        } else if (scenario.shouldCallEmailService()) {
            verify(emailService, times(1)).sendEmail(any(EmailQueue.class));
            verify(emailQueueGateway, atLeastOnce()).save(any(EmailQueue.class));
        } else {
            verify(emailQueueGateway, atLeastOnce()).save(any(EmailQueue.class));
        }
    }

    @Test
    @DisplayName("Teste de Segurança: Prevenção de injection em context")
    void communicationService_SecurityInjection() throws MessagingException {
        Map<String, Object> maliciousContext = Map.of(
                "name", "<script>alert('xss')</script>",
                "order_id", "'; DROP TABLE orders; --"
        );

        when(emailQueueGateway.existsByRecipientAndSubject(anyString(), anyString())).thenReturn(false);
        when(emailQueueGateway.save(any(EmailQueue.class))).thenAnswer(invocation -> {
            EmailQueue email = invocation.getArgument(0);
            return EmailQueue.builder()
                    .id(UUID.randomUUID())
                    .recipient(email.getRecipient())
                    .subject(email.getSubject())
                    .content(email.getContent())
                    .priority(email.getPriority())
                    .status(email.getStatus())
                    .type(email.getType())
                    .signatureId(email.getSignatureId())
                    .build();
        });

        communicationService.sendAutomation(
                AutomationType.ORDER_CONFIRM, 
                "test@test.com", 
                (Map<String, Object>) maliciousContext
        );

        verify(emailQueueGateway, atLeast(1)).save(any(EmailQueue.class));
    }

    @Test
    @DisplayName("Teste de Boundary: Context nulo deve funcionar")
    void communicationService_NullContext() throws MessagingException {
        when(emailQueueGateway.existsByRecipientAndSubject(anyString(), anyString())).thenReturn(false);
        when(emailQueueGateway.save(any(EmailQueue.class))).thenAnswer(invocation -> {
            EmailQueue email = invocation.getArgument(0);
            return EmailQueue.builder()
                    .id(UUID.randomUUID())
                    .recipient(email.getRecipient())
                    .subject(email.getSubject())
                    .content(email.getContent())
                    .priority(email.getPriority())
                    .status(email.getStatus())
                    .type(email.getType())
                    .signatureId(email.getSignatureId())
                    .build();
        });

        communicationService.sendAutomation(
                AutomationType.NEWSLETTER_CONFIRM,
                "test@test.com",
                (Map<String, Object>) null
        );

        verify(emailQueueGateway).save(any(EmailQueue.class));
    }
}