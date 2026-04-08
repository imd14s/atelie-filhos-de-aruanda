package com.atelie.ecommerce.application.service.subscription;

import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.subscription.dto.SubscriptionRequest;
import com.atelie.ecommerce.domain.subscription.gateway.SubscriptionGateway;
import com.atelie.ecommerce.domain.subscription.model.Subscription;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.customer.repository.JpaUserAddressRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionFrequencyRuleEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionPlanRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;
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

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserSubscriptionServiceDDTTest {

    @Mock
    private JpaSubscriptionRepository subscriptionRepository;
    @Mock
    private JpaSubscriptionPlanRepository planRepository;
    @Mock
    private JpaUserRepository userRepository;
    @Mock
    private JpaProductRepository productRepository;
    @Mock
    private JpaUserAddressRepository addressRepository;
    @Mock
    private SubscriptionGateway subscriptionGateway;
    @Mock
    private com.atelie.ecommerce.application.service.payment.PaymentService paymentService;
    @Mock
    private com.atelie.ecommerce.application.service.shipping.J3FlexCepService j3FlexCepService;
    @Mock
    private SubscriptionCouponService couponService;

    @InjectMocks
    private UserSubscriptionService service;

    enum SecurityLevel { LOW, MEDIUM, HIGH }

    record CreateSubscriptionScenario(
        String description,
        UUID userId,
        UUID planId,
        String frequency,
        boolean userExists,
        boolean planExists,
        boolean frequencyValid,
        Class<? extends Exception> expectedErrorType
    ) {}

    @Nested
    @DisplayName("Gestão de Assinaturas de Usuário - DDT")
    class UserSubscriptionBatch {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideCreateScenarios")
        void createSubscription_Scenarios(CreateSubscriptionScenario scenario) {
            // Setup
            if (scenario.userExists()) {
                when(userRepository.findById(scenario.userId())).thenReturn(Optional.of(mock(com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity.class)));
            } else {
                when(userRepository.findById(scenario.userId())).thenReturn(Optional.empty());
            }

            if (scenario.planExists()) {
                SubscriptionPlanEntity plan = mock(SubscriptionPlanEntity.class);
                when(plan.getBasePrice()).thenReturn(new BigDecimal("100.00"));
                
                SubscriptionFrequencyRuleEntity rule = mock(SubscriptionFrequencyRuleEntity.class);
                when(rule.getFrequency()).thenReturn(scenario.frequency());
                
                if (scenario.frequencyValid()) {
                    when(plan.getFrequencyRules()).thenReturn(List.of(rule));
                } else {
                    when(plan.getFrequencyRules()).thenReturn(List.of());
                }
                when(planRepository.findById(scenario.planId())).thenReturn(Optional.of(plan));
            } else {
                when(planRepository.findById(scenario.planId())).thenReturn(Optional.empty());
            }

            when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            // Configurações padrão de sucesso
            lenient().when(paymentService.getOrCreateCustomerId(any(UUID.class))).thenReturn("customer-123");
            lenient().when(paymentService.saveCard(anyString(), anyString())).thenReturn(mock(com.atelie.ecommerce.domain.payment.model.SavedCard.class));
            lenient().when(j3FlexCepService.isEligible(anyString())).thenReturn(true);

            SubscriptionRequest request = new SubscriptionRequest(scenario.planId(), scenario.frequency(), "token", null, true, new ArrayList<>());

            // Execute
            if (scenario.expectedErrorType() != null) {
                assertThrows(scenario.expectedErrorType(), () -> service.createSubscription(scenario.userId(), request));
            } else {
                assertDoesNotThrow(() -> {
                    Subscription result = service.createSubscription(scenario.userId(), request);
                    assertNotNull(result);
                });
            }
        }

        static Stream<CreateSubscriptionScenario> provideCreateScenarios() {
            UUID u1 = UUID.randomUUID();
            UUID p1 = UUID.randomUUID();
            return Stream.of(
                new CreateSubscriptionScenario("T01: [CF] Criar assinatura válida mensal", u1, p1, "MONTHLY", true, true, true, null),
                new CreateSubscriptionScenario("T02: [BC] Usuário não encontrado", u1, p1, "MONTHLY", false, true, true, NotFoundException.class),
                new CreateSubscriptionScenario("T03: [BC] Plano não encontrado", u1, p1, "MONTHLY", true, false, true, NotFoundException.class),
                new CreateSubscriptionScenario("T04: [BC] Frequência inválida para o plano", u1, p1, "WEEKLY", true, true, false, IllegalArgumentException.class),
                new CreateSubscriptionScenario("T05: [SI] XSS no parâmetro de frequência (simulado)", u1, p1, "<script>alert('XSS')</script>", true, true, false, IllegalArgumentException.class)
            );
        }
    }
}
