package com.atelie.ecommerce.application.service.crm;

import com.atelie.ecommerce.domain.crm.model.CustomerMessage;
import com.atelie.ecommerce.domain.crm.repository.CustomerMessageRepository;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.infrastructure.persistence.crm.CustomerMessageEntity;
import com.atelie.ecommerce.infrastructure.persistence.crm.JpaCustomerMessageRepository;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CustomerMessageServiceDDTTest {

    @Mock
    private JpaCustomerMessageRepository messageRepository;
    @Mock
    private CommunicationService communicationService;
    @InjectMocks
    private CustomerMessageService service;

    enum SecurityLevel { LOW, MEDIUM, HIGH }

    record MessageScenario(
        String description,
        String name,
        String email,
        String subject,
        String content,
        Class<? extends Exception> expectedErrorType,
        SecurityLevel securityLevel
    ) {}

    @Nested
    @DisplayName("Formulário de Contato - DDT")
    class ContactFormBatch {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideMessageScenarios")
        void receiveContactForm_Scenarios(MessageScenario scenario) {
            if (scenario.expectedErrorType() == null) {
                when(messageRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            }

            CustomerMessage message = CustomerMessage.builder()
                .name(scenario.name())
                .email(scenario.email())
                .subject(scenario.subject())
                .message(scenario.content())
                .build();

            if (scenario.expectedErrorType() != null) {
                assertThrows(scenario.expectedErrorType(), () -> service.receiveContactForm(message));
            } else {
                assertDoesNotThrow(() -> service.receiveContactForm(message));
                verify(messageRepository).save(any());
                
                // Resolvendo ambiguidade de sobrecarga com casting genérico seguro
                // O serviço passa null para email (usa email padrão do admin)
                verify(communicationService, atLeastOnce()).sendAutomation(
                        any(AutomationType.class),
                        isNull(),  // O serviço intencionalmente passa null para usar email padrão do admin
                        anyMap()
                );
            }
        }

        static Stream<MessageScenario> provideMessageScenarios() {
            return Stream.of(
                new MessageScenario("T01: [CF] Enviar mensagem válida", "João", "joao@teste.com", "Dúvida", "Olá, gostaria de informações", null, SecurityLevel.LOW),
                new MessageScenario("T08: [SI] XSS no conteúdo da mensagem", "Hacker", "hacker@evil.com", "XSS", "<script>alert('xss')</script>", null, SecurityLevel.HIGH),
                new MessageScenario("T16: [SI] SQL Injection no conteúdo", "Hacker", "hacker@evil.com", "SQLI", "'; DROP TABLE messages;--", null, SecurityLevel.HIGH)
            );
        }
    }

    @Nested
    @DisplayName("Resposta a Mensagens - DDT")
    class ReplyBatch {
        @ParameterizedTest(name = "{0}")
        @MethodSource("provideReplyScenarios")
        void replyToMessage_Scenarios(String description, String id, String reply, Class<? extends Exception> expectedError) {
            if (expectedError == NotFoundException.class) {
                when(messageRepository.findById(any())).thenReturn(Optional.empty());
            } else {
                CustomerMessageEntity entity = new CustomerMessageEntity();
                entity.setId(UUID.fromString(id));
                entity.setEmail("cliente@teste.com");
                when(messageRepository.findById(UUID.fromString(id))).thenReturn(Optional.of(entity));
                when(messageRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            }

            if (expectedError != null) {
                assertThrows(expectedError, () -> service.replyToMessage(id, reply));
            } else {
                assertDoesNotThrow(() -> service.replyToMessage(id, reply));
                verify(messageRepository).save(any());
            }
        }

        static Stream<org.junit.jupiter.params.provider.Arguments> provideReplyScenarios() {
            String mid = UUID.randomUUID().toString();
            return Stream.of(
                org.junit.jupiter.params.provider.Arguments.of("T10: [CF] Responder mensagem existente", mid, "Sua dúvida foi respondida", null),
                org.junit.jupiter.params.provider.Arguments.of("T11: [BC] Responder mensagem inexistente", UUID.randomUUID().toString(), "Ops", NotFoundException.class)
            );
        }
    }
}
