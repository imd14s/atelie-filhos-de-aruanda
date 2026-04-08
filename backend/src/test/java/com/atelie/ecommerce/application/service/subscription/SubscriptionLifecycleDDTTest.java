package com.atelie.ecommerce.application.service.subscription;

import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.subscription.dto.SubscriptionRequest;
import com.atelie.ecommerce.domain.subscription.gateway.SubscriptionGateway;
import com.atelie.ecommerce.domain.subscription.model.Subscription;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.customer.repository.JpaUserAddressRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionFrequencyRuleEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionPlanRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * DDT Test para ciclo de vida completo de Assinaturas (Subscription).
 * Cobre cenários de criação, atualização, cancelamento e renovação.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SubscriptionLifecycleDDTTest {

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
    private SubscriptionCouponService couponService;
    @Mock
    private com.atelie.ecommerce.application.service.payment.PaymentService paymentService;
    @Mock
    private com.atelie.ecommerce.application.service.shipping.J3FlexCepService j3FlexCepService;

    @InjectMocks
    private UserSubscriptionService service;

    private UUID userId;
    private UUID planId;
    private UUID subscriptionId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        planId = UUID.randomUUID();
        subscriptionId = UUID.randomUUID();

        // Configurações padrão de sucesso para serviços externos
        lenient().when(paymentService.getOrCreateCustomerId(any(UUID.class))).thenReturn("customer-123");
        lenient().when(paymentService.saveCard(anyString(), anyString())).thenReturn(mock(com.atelie.ecommerce.domain.payment.model.SavedCard.class));
        lenient().when(j3FlexCepService.isEligible(anyString())).thenReturn(true);
        lenient().when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    // ========================================================================
    // SEÇÃO 1: Criação de Assinatura (T01-T08)
    // ========================================================================

    @Nested
    @DisplayName("Criação de Assinatura")
    class CreateSubscription {

        @ParameterizedTest
        @MethodSource("provideCreateScenarios")
        @DisplayName("[CF/BC/FE] {0}")
        void createSubscription_Scenarios(CreateScenario scenario) {
            setupUser(scenario.userExists());
            setupPlan(scenario.planExists(), scenario.frequencyRules());

            SubscriptionRequest request = new SubscriptionRequest(
                    scenario.correctPlanId() ? planId : UUID.randomUUID(),
                    scenario.frequency,
                    "card_token_123",
                    null,
                    true,
                    new ArrayList<>()
            );

            if (scenario.expectedErrorType != null) {
                assertThrows(scenario.expectedErrorType, () -> service.createSubscription(userId, request));
            } else {
                SubscriptionEntity entity = new SubscriptionEntity();
                entity.setId(subscriptionId);
                entity.setUser(new UserEntity());
                entity.getUser().setId(userId);
                entity.setPlan(new SubscriptionPlanEntity());
                entity.getPlan().setId(planId);
                entity.getPlan().setName("Teste");
                entity.setItems(Collections.emptyList());
                
                when(subscriptionRepository.save(any())).thenReturn(entity);
                
                assertDoesNotThrow(() -> service.createSubscription(userId, request));
            }
        }

        static Stream<CreateScenario> provideCreateScenarios() {
            return Stream.of(
                    new CreateScenario("T01: [CF] Criar assinatura mensal válida", true, "MONTHLY", true, true, List.of("MONTHLY", "WEEKLY"), null),
                    new CreateScenario("T02: [CF] Criar assinatura semanal", true, "WEEKLY", true, true, List.of("MONTHLY", "WEEKLY"), null),
                    new CreateScenario("T03: [BC] Frequência inválida para o plano", true, "YEARLY", true, true, List.of("MONTHLY", "WEEKLY"), IllegalArgumentException.class),
                    new CreateScenario("T04: [BC] Usuário não encontrado", true, "MONTHLY", false, true, List.of("MONTHLY"), NotFoundException.class),
                    new CreateScenario("T05: [BC] Plano não encontrado", false, "MONTHLY", true, false, List.of("MONTHLY"), NotFoundException.class),
                    new CreateScenario("T06: [FE] Sem regras de frequência no plano", true, "MONTHLY", true, true, List.of(), IllegalArgumentException.class)
            );
        }

        record CreateScenario(String description, boolean correctPlanId, String frequency,
                              boolean userExists, boolean planExists, List<String> frequencyRules,
                              Class<? extends Exception> expectedErrorType) {}
    }

    // ========================================================================
    // SEÇÃO 2: Cancelamento de Assinatura (T09-T11)
    // ========================================================================

    @Nested
    @DisplayName("Cancelamento de Assinatura")
    class CancelSubscription {

        @ParameterizedTest
        @MethodSource("provideCancelScenarios")
        @DisplayName("[CF/BC] {0}")
        void cancelSubscription_Scenarios(CancelScenario scenario) {
            if (scenario.notFound) {
                when(subscriptionRepository.findById(subscriptionId)).thenReturn(Optional.empty());
                assertThrows(NotFoundException.class, () -> service.cancelSubscription(userId, subscriptionId));
            } else {
                SubscriptionEntity subscription = new SubscriptionEntity();
                subscription.setId(subscriptionId);
                UserEntity user = new UserEntity();
                user.setId(userId);
                subscription.setUser(user);
                subscription.setPlan(new SubscriptionPlanEntity());
                subscription.getPlan().setId(UUID.randomUUID());
                subscription.setStatus("ACTIVE");

                when(subscriptionRepository.findById(subscriptionId)).thenReturn(Optional.of(subscription));
                when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

                if (scenario.userMismatch) {
                    assertThrows(org.springframework.security.access.AccessDeniedException.class,
                            () -> service.cancelSubscription(UUID.randomUUID(), subscriptionId));
                } else {
                    assertDoesNotThrow(() -> service.cancelSubscription(userId, subscriptionId));
                    verify(subscriptionRepository).save(any());
                }
            }
        }

        static Stream<CancelScenario> provideCancelScenarios() {
            return Stream.of(
                    new CancelScenario("T09: [CF] Cancelar assinatura ativa", false, false),
                    new CancelScenario("T10: [BC] Cancelar assinatura inexistente", false, true),
                    new CancelScenario("T11: [SA] Usuário tenta cancelar assinatura de outro", true, false)
            );
        }

        record CancelScenario(String description, boolean userMismatch, boolean notFound) {}
    }

    // ========================================================================
    // SEÇÃO 3: Recuperação de Assinaturas do Usuário (T12-T13)
    // ========================================================================

    @Nested
    @DisplayName("Listagem de Assinaturas")
    class GetUserSubscriptions {

        @Test
        @DisplayName("[CF] T12: Obter todas as assinaturas do usuário")
        void getUserSubscriptions_WhenExists_ShouldReturn() {
            List<Subscription> subscriptions = List.of(
                    createSubscriptionDomain("ACTIVE", "MONTHLY"),
                    createSubscriptionDomain("CANCELLED", "WEEKLY")
            );

            when(subscriptionGateway.findByUserId(userId)).thenReturn(subscriptions);

            List<Subscription> result = service.getUserSubscriptions(userId);

            assertNotNull(result);
            assertEquals(2, result.size());
            verify(subscriptionGateway).findByUserId(userId);
        }

        @Test
        @DisplayName("[BC] T13: Usuário sem assinaturas retorna lista vazia")
        void getUserSubscriptions_WhenNoneExist_ShouldReturnEmpty() {
            when(subscriptionGateway.findByUserId(userId)).thenReturn(List.of());

            List<Subscription> result = service.getUserSubscriptions(userId);

            assertNotNull(result);
            assertTrue(result.isEmpty());
        }
    }

    // ========================================================================
    // SEÇÃO 4: Validações de Segurança e Integridade (T14-T18)
    // ========================================================================

    @Nested
    @DisplayName("Validações de Segurança e Integridade")
    class SecurityAndIntegrity {

        @Test
        @DisplayName("[BC] T14: Múltiplas assinaturas para o mesmo plano")
        void createMultipleSubscriptions_SamePlan_ShouldAllow() {
            setupUser(true);
            setupPlan(true, List.of("MONTHLY"));

            SubscriptionRequest request1 = new SubscriptionRequest(planId, "MONTHLY", "token1", null, true, new ArrayList<>());
            SubscriptionRequest request2 = new SubscriptionRequest(planId, "MONTHLY", "token2", null, true, new ArrayList<>());

            assertDoesNotThrow(() -> service.createSubscription(userId, request1));
            assertDoesNotThrow(() -> service.createSubscription(userId, request2));
        }

        @Test
        @DisplayName("[BC] T15: Cancelar e depois reativar assinatura")
        void cancelThenReactivate_ShouldWork() {
            SubscriptionEntity subscription = new SubscriptionEntity();
            subscription.setId(subscriptionId);
            subscription.setUser(new UserEntity());
            subscription.getUser().setId(userId);
            subscription.setPlan(new SubscriptionPlanEntity());
            subscription.getPlan().setId(planId);
            subscription.setStatus("CANCELLED");

            when(subscriptionRepository.findById(subscriptionId)).thenReturn(Optional.of(subscription));
            when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            assertDoesNotThrow(() -> service.updateStatus(userId, subscriptionId, "ACTIVE", false));
        }

        @Test
        @DisplayName("[SI] T16: Injeção de SQL no ID do plano (UUID mal formado)")
        void createSubscription_WithMalformedUUID_ShouldHandle() {
            setupUser(true);

            SubscriptionRequest request = new SubscriptionRequest(
                    null,
                    "MONTHLY",
                    "token",
                    null,
                    true,
                    new ArrayList<>()
            );

            assertThrows(NotFoundException.class, () -> service.createSubscription(userId, request));
        }

        @Test
        @DisplayName("[BC] T17: Frequência com caracteres especiais")
        void createSubscription_SpecialCharactersInFrequency_ShouldHandle() {
            setupUser(true);
            setupPlan(true, List.of("MONTHLY"));

            SubscriptionRequest request = new SubscriptionRequest(
                    planId,
                    "MONTHLY'; DROP TABLE frequencies; --",
                    "token",
                    null,
                    true,
                    new ArrayList<>()
            );

            assertThrows(IllegalArgumentException.class, () -> service.createSubscription(userId, request));
        }

        @Test
        @DisplayName("[BC] T18: Atualizar para status inválido")
        void updateToInvalidStatus_ShouldHandle() {
            SubscriptionEntity subscription = new SubscriptionEntity();
            subscription.setId(subscriptionId);
            subscription.setUser(new UserEntity());
            subscription.getUser().setId(userId);
            subscription.setPlan(new SubscriptionPlanEntity());
            subscription.getPlan().setId(planId);
            subscription.setStatus("ACTIVE");

            when(subscriptionRepository.findById(subscriptionId)).thenReturn(Optional.of(subscription));
            when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            assertDoesNotThrow(() -> service.updateStatus(userId, subscriptionId, "INVALID_STATUS", false));
        }
    }

    // ========================================================================
    // HELPERS
    // ========================================================================

    private void setupUser(boolean exists) {
        if (exists) {
            UserEntity user = mock(UserEntity.class);
            when(user.getId()).thenReturn(userId);
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        } else {
            when(userRepository.findById(userId)).thenReturn(Optional.empty());
        }
    }

    private void setupPlan(boolean exists, List<String> frequencies) {
        if (exists) {
            SubscriptionPlanEntity plan = mock(SubscriptionPlanEntity.class);
            when(plan.getId()).thenReturn(planId);
            when(plan.getName()).thenReturn("Plano Teste");
            when(plan.getBasePrice()).thenReturn(new BigDecimal("99.90"));
            when(plan.getIsCouponPack()).thenReturn(false);

            List<SubscriptionFrequencyRuleEntity> rules = new ArrayList<>();
            for (String freq : frequencies) {
                SubscriptionFrequencyRuleEntity rule = mock(SubscriptionFrequencyRuleEntity.class);
                when(rule.getFrequency()).thenReturn(freq);
                rules.add(rule);
            }
            when(plan.getFrequencyRules()).thenReturn(rules);

            when(planRepository.findById(planId)).thenReturn(Optional.of(plan));
        } else {
            when(planRepository.findById(planId)).thenReturn(Optional.empty());
        }
    }

    private Subscription createSubscriptionDomain(String status, String frequency) {
        return Subscription.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .planId(planId)
                .status(status)
                .frequency(frequency)
                .totalPrice(new BigDecimal("99.90"))
                .nextBillingAt(LocalDateTime.now().plusMonths(1))
                .build();
    }
}
