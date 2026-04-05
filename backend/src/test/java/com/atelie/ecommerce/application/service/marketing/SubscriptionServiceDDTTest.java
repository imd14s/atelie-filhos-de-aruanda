package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.model.Subscription;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaMarketingSubscriptionRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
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

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SubscriptionServiceDDTTest {

    @Mock
    private JpaMarketingSubscriptionRepository subscriptionRepository;
    @Mock
    private CouponService couponService;
    @Mock
    private EmailQueueService emailQueueService;
    
    @InjectMocks
    private SubscriptionService service;

    record RenewalScenario(
        String description,
        List<SubscriptionEntity> toRenew,
        boolean expectEmail,
        boolean expectCoupon
    ) {}

    @Nested
    @DisplayName("Processamento de Renovação Diária - DDT")
    class RenewalBatch {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideRenewalScenarios")
        void processDailyRenewals_Scenarios(RenewalScenario scenario) {
            // Setup
            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(anyString(), any()))
                .thenReturn(scenario.toRenew());
            
            if (!scenario.toRenew().isEmpty()) {
                SubscriptionEntity entity = scenario.toRenew().get(0);
                when(subscriptionRepository.findById(entity.getId())).thenReturn(Optional.of(entity));
            }

            // Execute
            assertDoesNotThrow(() -> service.processDailyRenewals());

            // Verify
            if (scenario.expectEmail()) {
                verify(emailQueueService, atLeastOnce()).save(any());
            }
            if (scenario.expectCoupon()) {
                verify(couponService, atLeastOnce()).create(any());
            }
        }

        static Stream<RenewalScenario> provideRenewalScenarios() {
            UUID sid = UUID.randomUUID();
            SubscriptionEntity sub = SubscriptionEntity.builder()
                .id(sid)
                .status("ACTIVE")
                .frequency("MONTHLY")
                .nextBillingAt(LocalDateTime.now().minusDays(1))
                .build();
            // UserEntity for toDomain mapping
            com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity user = mock(com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity.class);
            when(user.getId()).thenReturn(UUID.randomUUID());
            sub.setUser(user);

            return Stream.of(
                new RenewalScenario("T01: [CF] Renovar uma assinatura pendente", List.of(sub), true, true),
                new RenewalScenario("T02: [CF] Sem assinaturas para renovar", List.of(), false, false)
            );
        }
    }
}
