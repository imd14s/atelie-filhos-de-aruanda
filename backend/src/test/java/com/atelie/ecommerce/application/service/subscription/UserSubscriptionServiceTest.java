package com.atelie.ecommerce.application.service.subscription;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionRequestDTO;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionRequestDTO.SubscriptionItemRequestDTO;
import com.atelie.ecommerce.domain.subscription.gateway.SubscriptionGateway;
import com.atelie.ecommerce.domain.subscription.model.Subscription;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.customer.repository.JpaUserAddressRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionFrequencyRuleEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionPlanRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;

/**
 * DDT Suite para UserSubscriptionService (CP-1.5).
 * Validando a camada de aplicação desacoplada da infraestrutura.
 */
@ExtendWith(MockitoExtension.class)
class UserSubscriptionServiceTest {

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
    private com.atelie.ecommerce.application.service.shipping.J3FlexCepService j3FlexCepService;
    @Mock
    private com.atelie.ecommerce.application.service.payment.PaymentService paymentService;
    @Mock
    private com.atelie.ecommerce.application.service.subscription.SubscriptionCouponService couponService;

    @InjectMocks
    private UserSubscriptionService service;

    private UUID userId;
    private UUID subscriptionId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        subscriptionId = UUID.randomUUID();
    }

    @Test
    void shouldReturnUserSubscriptions() {
        when(subscriptionGateway.findByUserId(userId)).thenReturn(List.of());
        
        List<Subscription> result = service.getUserSubscriptions(userId);
        
        assertNotNull(result);
        verify(subscriptionGateway).findByUserId(userId);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("createSubscriptionTestCases")
    void shouldHandleCreateSubscription(SubscriptionTestCase testCase) {
        // Arrange
        UUID planId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        var item = new com.atelie.ecommerce.domain.subscription.dto.SubscriptionRequest.SubscriptionItem(productId, 1);
        var domainRequest = com.atelie.ecommerce.domain.subscription.dto.SubscriptionRequest.create(
            planId, testCase.frequency, "token", null, true, new java.util.ArrayList<>(List.of(item))
        );

        if (testCase.userExists) {
            when(userRepository.findById(userId)).thenReturn(Optional.of(new UserEntity()));
        } else {
            when(userRepository.findById(userId)).thenReturn(Optional.empty());
        }

        if (testCase.userExists && testCase.planExists) {
            SubscriptionPlanEntity plan = new SubscriptionPlanEntity();
            plan.setId(planId);
            plan.setName("Premium");
            plan.setBasePrice(BigDecimal.TEN);
            
            SubscriptionFrequencyRuleEntity rule = new SubscriptionFrequencyRuleEntity();
            rule.setId(UUID.randomUUID());
            rule.setFrequency("MONTHLY");
            plan.setFrequencyRules(List.of(rule));
            
            when(planRepository.findById(planId)).thenReturn(Optional.of(plan));

            if (testCase.frequencyValid) {
                // Configurar mocks para passar pela validação de pagamento e CEP
                lenient().when(paymentService.getOrCreateCustomerId(any(UUID.class))).thenReturn("customer-123");
                lenient().when(paymentService.saveCard(anyString(), anyString())).thenReturn(mock(com.atelie.ecommerce.domain.payment.model.SavedCard.class));
                lenient().when(j3FlexCepService.isEligible(anyString())).thenReturn(true);

                ProductEntity product = new ProductEntity();
                product.setId(productId);
                product.setName("Produto Teste");
                product.setPrice(BigDecimal.valueOf(50.0));
                
                when(productRepository.findById(productId)).thenReturn(Optional.of(product));
                
                SubscriptionEntity entity = new SubscriptionEntity();
                entity.setId(subscriptionId);
                entity.setUser(new UserEntity());
                entity.getUser().setId(userId);
                entity.setPlan(plan);
                entity.setItems(Collections.emptyList());
                
                when(subscriptionRepository.save(any())).thenReturn(entity);
            } else if (testCase.productFound) {
                ProductEntity product = new ProductEntity();
                product.setId(productId);
                product.setName("Produto Teste");
                product.setPrice(BigDecimal.valueOf(50.0));
                
                lenient().when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            } else if (!testCase.frequencyValid) {
                lenient().when(productRepository.findById(productId)).thenReturn(Optional.empty());
            }
        } else if (testCase.userExists) {
            when(planRepository.findById(planId)).thenReturn(Optional.empty());
        }

        // Act & Assert
        if (testCase.expectedException != null) {
            assertThrows(testCase.expectedException, () -> service.createSubscription(userId, domainRequest));
        } else {
            Subscription result = service.createSubscription(userId, domainRequest);
            assertNotNull(result);
            assertEquals(subscriptionId, result.getId());
        }
    }

    @Test
    void shouldUpdateStatusSucceeds() {
        SubscriptionEntity entity = new SubscriptionEntity();
        entity.setId(subscriptionId);
        entity.setUser(new UserEntity());
        entity.getUser().setId(userId);
        entity.setPlan(new SubscriptionPlanEntity());
        entity.getPlan().setName("Teste");

        when(subscriptionRepository.findById(subscriptionId)).thenReturn(Optional.of(entity));
        when(subscriptionRepository.save(any())).thenReturn(entity);

        Subscription result = service.updateStatus(userId, subscriptionId, "ACTIVE", false);

        assertNotNull(result);
        assertEquals("ACTIVE", entity.getStatus());
    }

    private static Stream<Arguments> createSubscriptionTestCases() {
        return Stream.of(
            Arguments.of(new SubscriptionTestCase("Sucesso", true, true, "MONTHLY", true, true, null)),
            Arguments.of(new SubscriptionTestCase("Usuário não encontrado", false, false, "MONTHLY", false, false, NotFoundException.class)),
            Arguments.of(new SubscriptionTestCase("Plano não encontrado", true, false, "MONTHLY", false, false, NotFoundException.class)),
            Arguments.of(new SubscriptionTestCase("Frequência inválida", true, true, "ANNUAL", false, false, IllegalArgumentException.class))
        );
    }

    static class SubscriptionTestCase {
        String name;
        boolean userExists;
        boolean planExists;
        String frequency;
        boolean frequencyValid;
        boolean productFound;
        Class<? extends Exception> expectedException;

        public SubscriptionTestCase(String name, boolean userExists, boolean planExists, String frequency, 
                                   boolean frequencyValid, boolean productFound, Class<? extends Exception> expectedException) {
            this.name = name;
            this.userExists = userExists;
            this.planExists = planExists;
            this.frequency = frequency;
            this.frequencyValid = frequencyValid;
            this.productFound = productFound;
            this.expectedException = expectedException;
        }

        @Override
        public String toString() { return name; }
    }
}
