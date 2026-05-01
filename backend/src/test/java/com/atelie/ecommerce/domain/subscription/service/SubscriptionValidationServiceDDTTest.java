package com.atelie.ecommerce.domain.subscription.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.atelie.ecommerce.domain.subscription.gateway.SubscriptionGateway;
import com.atelie.ecommerce.domain.subscription.model.Subscription;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SubscriptionValidationServiceDDTTest {

    @Mock
    private SubscriptionGateway subscriptionGateway;

    @InjectMocks
    private SubscriptionValidationService service;

    enum SecurityLevel {
        LOW, MEDIUM, HIGH
    }

    record ValidationScenario(String description, UUID userId, 
            List<Subscription> subscriptions, boolean expectedResult, 
            Class<? extends Exception> expectedError, SecurityLevel securityLevel) {
    }

    @Nested
    @DisplayName("Validação de Assinatura Ativa - DDT")
    class ValidationBatch {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideValidationScenarios")
        void hasActiveSubscription_Scenarios(ValidationScenario scenario) {
            if (scenario.userId() != null) {
                when(subscriptionGateway.findByUserId(scenario.userId()))
                        .thenReturn(scenario.subscriptions() != null ? scenario.subscriptions() : List.of());
            }

            if (scenario.expectedError() != null) {
                assertThrows(scenario.expectedError(), 
                    () -> service.hasActiveSubscription(scenario.userId()));
            } else {
                boolean result = service.hasActiveSubscription(scenario.userId());
                assertEquals(scenario.expectedResult(), result);
            }
        }

        static Stream<ValidationScenario> provideValidationScenarios() {
            UUID user1 = UUID.randomUUID();
            UUID user2 = UUID.randomUUID();
            UUID user3 = UUID.randomUUID();
            LocalDateTime now = LocalDateTime.now();
            
            Subscription activeSub = mock(Subscription.class);
            when(activeSub.getStatus()).thenReturn("ACTIVE");
            
            Subscription expiredSub = mock(Subscription.class);
            when(expiredSub.getStatus()).thenReturn("EXPIRED");
            
            Subscription canceledSub = mock(Subscription.class);
            when(canceledSub.getStatus()).thenReturn("CANCELED");
            
            Subscription pausedSub = mock(Subscription.class);
            when(pausedSub.getStatus()).thenReturn("PAUSED");
            
            Subscription activeLowerCase = mock(Subscription.class);
            when(activeLowerCase.getStatus()).thenReturn("active");
            
            Subscription activeUpperCase = mock(Subscription.class);
            when(activeUpperCase.getStatus()).thenReturn("ACTIVE");
            
            return Stream.of(
                new ValidationScenario("T01: [CF] Usuário com assinatura ativa", user1, 
                    List.of(activeSub), true, null, SecurityLevel.LOW),
                new ValidationScenario("T02: [CF] Usuário sem assinaturas", user1, 
                    List.of(), false, null, SecurityLevel.LOW),
                new ValidationScenario("T03: [CF] Usuário com múltiplas assinaturas (uma ativa)", user1, 
                    List.of(expiredSub, activeSub, canceledSub), true, null, SecurityLevel.LOW),
                new ValidationScenario("T04: [FE] Usuário com apenas assinaturas expiradas", user2, 
                    List.of(expiredSub), false, null, SecurityLevel.LOW),
                new ValidationScenario("T05: [FE] Usuário com apenas assinatura cancelada", user2, 
                    List.of(canceledSub), false, null, SecurityLevel.LOW),
                new ValidationScenario("T06: [FE] Usuário com assinatura pausada", user2, 
                    List.of(pausedSub), false, null, SecurityLevel.LOW),
                new ValidationScenario("T07: [BC] Status 'active' (minúsculo)", user1, 
                    List.of(activeLowerCase), true, null, SecurityLevel.LOW),
                new ValidationScenario("T08: [BC] Status 'ACTIVE' (maiúsculo)", user1, 
                    List.of(activeUpperCase), true, null, SecurityLevel.LOW),
                new ValidationScenario("T09: [BC] Lista nula (tratar como vazia)", null, 
                    null, false, null, SecurityLevel.LOW),
                new ValidationScenario("T10: [SA] UUID vazio (lista vazia)", UUID.fromString("00000000-0000-0000-0000-000000000000"), 
                    List.of(), false, null, SecurityLevel.HIGH),
                new ValidationScenario("T11: [BC] Assinatura com status null", user3, 
                    List.of(mock(Subscription.class)), false, null, SecurityLevel.LOW),
                new ValidationScenario("T12: [FE] Assinaturas mistas (ativas e canceladas)", user1, 
                    List.of(canceledSub, activeSub, expiredSub), true, null, SecurityLevel.LOW));
        }
    }
}