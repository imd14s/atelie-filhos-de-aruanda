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
import org.springframework.security.access.AccessDeniedException;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.api.subscription.dto.SubscriptionRequestDTO;
import com.atelie.ecommerce.api.subscription.dto.SubscriptionRequestDTO.SubscriptionItemRequestDTO;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.customer.entity.UserAddressEntity;
import com.atelie.ecommerce.infrastructure.persistence.customer.repository.JpaUserAddressRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionFrequencyRuleEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionPlanRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;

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

    @InjectMocks
    private UserSubscriptionService subscriptionService;

    private static final String VALID_USER_ID = "00000000-0000-0000-0000-000000000001";
    private static final String VALID_PLAN_ID = "00000000-0000-0000-0000-000000000002";
    private static final String VALID_PRODUCT_ID = "00000000-0000-0000-0000-000000000003";

    @Test
    void getUserSubscriptions_Success() {
        UUID userId = UUID.fromString(VALID_USER_ID);
        when(subscriptionRepository.findByUserId(userId)).thenReturn(List.of(new SubscriptionEntity()));

        List<SubscriptionEntity> result = subscriptionService.getUserSubscriptions(userId);

        assertFalse(result.isEmpty());
        verify(subscriptionRepository).findByUserId(userId);
    }

    record SubscriptionTestCase(
            String description,
            boolean userExists,
            boolean planExists,
            String frequency,
            boolean productExists,
            UUID addressId,
            boolean hasItems,
            List<SubscriptionItemRequestDTO> items,
            Class<? extends Throwable> expectedException,
            String expectedMessage
    ) {}

    @ParameterizedTest(name = "{0}")
    @MethodSource("createSubscriptionScenarios")
    void createSubscription_Ddt(SubscriptionTestCase testCase) {
        UUID userId = UUID.fromString(VALID_USER_ID);
        UUID planId = UUID.fromString(VALID_PLAN_ID);
        UUID productId = UUID.fromString(VALID_PRODUCT_ID);

        SubscriptionItemRequestDTO itemReq = new SubscriptionItemRequestDTO(productId, 1);
        SubscriptionRequestDTO request = new SubscriptionRequestDTO(
                planId,
                testCase.frequency,
                "token",
                testCase.addressId,
                testCase.items != null ? testCase.items : (testCase.hasItems ? List.of(itemReq) : Collections.emptyList())
        );

        // Stubbings
        if (testCase.userExists) {
            when(userRepository.findById(userId)).thenReturn(Optional.of(new UserEntity()));
        } else {
            when(userRepository.findById(userId)).thenReturn(Optional.empty());
        }

        if (testCase.userExists) {
            if (testCase.planExists) {
                SubscriptionPlanEntity plan = SubscriptionPlanEntity.builder()
                        .id(planId)
                        .basePrice(BigDecimal.TEN)
                        .frequencyRules(List.of(
                            SubscriptionFrequencyRuleEntity.builder().frequency("WEEKLY").build(),
                            SubscriptionFrequencyRuleEntity.builder().frequency("MONTHLY").build()
                        ))
                        .build();
                when(planRepository.findById(planId)).thenReturn(Optional.of(plan));
            } else {
                when(planRepository.findById(planId)).thenReturn(Optional.empty());
            }
        }

        if (testCase.userExists && testCase.planExists && "WEEKLY".equals(testCase.frequency) || "MONTHLY".equals(testCase.frequency)) {
            if (testCase.addressId != null) {
                when(addressRepository.findById(testCase.addressId)).thenReturn(Optional.of(new UserAddressEntity()));
            }

            if (testCase.hasItems || (testCase.items != null && !testCase.items.isEmpty())) {
                if (testCase.productExists) {
                    ProductEntity product = mock(ProductEntity.class);
                    lenient().when(product.getId()).thenReturn(productId);
                    lenient().when(product.getPrice()).thenReturn(BigDecimal.TEN);
                    when(productRepository.findById(productId)).thenReturn(Optional.of(product));
                } else {
                    when(productRepository.findById(productId)).thenReturn(Optional.empty());
                }
            }
        }

        if (testCase.expectedException != null) {
            Throwable ex = assertThrows(testCase.expectedException, () -> subscriptionService.createSubscription(userId, request));
            if (testCase.expectedMessage != null) {
                assertTrue(ex.getMessage().contains(testCase.expectedMessage));
            }
        } else {
            when(subscriptionRepository.save(any())).thenAnswer(i -> i.getArgument(0));
            SubscriptionEntity result = subscriptionService.createSubscription(userId, request);
            assertNotNull(result);
            verify(subscriptionRepository).save(any());
        }
    }

    static Stream<Arguments> createSubscriptionScenarios() {
        return Stream.of(
                Arguments.of(new SubscriptionTestCase("Sucesso WEEKLY com itens e endereço", true, true, "WEEKLY", true, UUID.randomUUID(), true, null, null, null)),
                Arguments.of(new SubscriptionTestCase("Sucesso MONTHLY sem itens", true, true, "MONTHLY", true, null, false, null, null, null)),
                Arguments.of(new SubscriptionTestCase("Sucesso com itens null", true, true, "WEEKLY", true, null, false, null, null, null)),
                Arguments.of(new SubscriptionTestCase("Erro: Usuário não encontrado", false, true, "WEEKLY", true, null, true, null, NotFoundException.class, "Usuário não encontrado")),
                Arguments.of(new SubscriptionTestCase("Erro: Plano não encontrado", true, false, "WEEKLY", true, null, true, null, NotFoundException.class, "Plano não encontrado")),
                Arguments.of(new SubscriptionTestCase("Erro: Frequência inválida", true, true, "INVALID", true, null, true, null, IllegalArgumentException.class, "Freqüência inválida para este plano")),
                Arguments.of(new SubscriptionTestCase("Erro: Produto não encontrado", true, true, "WEEKLY", false, null, true, null, NotFoundException.class, "Produto não encontrado"))
        );
    }

    @Test
    void updateStatus_SubscriptionNotFound_ThrowsException() {
        UUID sid = UUID.randomUUID();
        when(subscriptionRepository.findById(sid)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> subscriptionService.updateStatus(UUID.randomUUID(), sid, "CANCELLED", false));
    }

    @Test
    void updateStatus_NotOwner_ThrowsAccessDenied() {
        UUID sid = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID otherId = UUID.randomUUID();
        
        UserEntity owner = new UserEntity();
        owner.setId(ownerId);
        
        SubscriptionEntity sub = SubscriptionEntity.builder().user(owner).build();
        when(subscriptionRepository.findById(sid)).thenReturn(Optional.of(sub));

        assertThrows(AccessDeniedException.class, () -> subscriptionService.updateStatus(otherId, sid, "CANCELLED", false));
    }

    @Test
    void updateStatus_ByAdmin_Success() {
        UUID sid = UUID.randomUUID();
        UserEntity owner = new UserEntity();
        owner.setId(UUID.randomUUID());
        
        SubscriptionEntity sub = SubscriptionEntity.builder().user(owner).status("ACTIVE").build();
        when(subscriptionRepository.findById(sid)).thenReturn(Optional.of(sub));
        when(subscriptionRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        SubscriptionEntity result = subscriptionService.updateStatus(UUID.randomUUID(), sid, "SUSPENDED", true);
        
        assertEquals("SUSPENDED", result.getStatus());
    }

    @Test
    void updateStatus_ByOwner_Success() {
        UUID sid = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UserEntity owner = new UserEntity();
        owner.setId(ownerId);
        
        SubscriptionEntity sub = SubscriptionEntity.builder().user(owner).status("ACTIVE").build();
        when(subscriptionRepository.findById(sid)).thenReturn(Optional.of(sub));
        when(subscriptionRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        SubscriptionEntity result = subscriptionService.updateStatus(ownerId, sid, "CANCELLED", false);
        
        assertEquals("CANCELLED", result.getStatus());
    }
}
