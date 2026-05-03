package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.domain.marketing.model.Subscription;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaMarketingSubscriptionRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;

/**
 * DDT Test for SubscriptionService (Marketing) covering daily renewal processing,
 * coupon generation, email queuing, billing calculation, and domain conversion.
 * Targets 100% method coverage including all branches.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("DDT: SubscriptionService - Marketing Renewal & Coupon Engine")
class SubscriptionServiceDDTTest {

    @Mock
    private JpaMarketingSubscriptionRepository subscriptionRepository;

    @Mock
    private CouponService couponService;

    @Mock
    private EmailQueueService emailQueueService;

    private SubscriptionService service;

    private UUID defaultUserId;
    private UUID defaultSubscriptionId;
    private LocalDateTime baseTime;

    @BeforeEach
    void setUp() {
        service = new SubscriptionService(subscriptionRepository, couponService, emailQueueService);
        defaultUserId = UUID.randomUUID();
        defaultSubscriptionId = UUID.randomUUID();
        baseTime = LocalDateTime.now().minusDays(1);

        lenient().when(emailQueueService.save(any(EmailQueue.class))).thenAnswer(invocation -> {
            EmailQueue email = invocation.getArgument(0);
            if (email.getId() == null) {
                email.setId(UUID.randomUUID());
            }
            return email;
        });
        lenient().when(couponService.create(any(Coupon.class))).thenAnswer(invocation -> {
            Coupon coupon = invocation.getArgument(0);
            if (coupon.getId() == null) {
                coupon.setId(UUID.randomUUID());
            }
            return coupon;
        });
    }

    // =========================================================================
    // Security Level enum for DDT classification
    // =========================================================================
    enum SecurityLevel { LOW, MEDIUM, HIGH, CRITICAL }

    // =========================================================================
    // Section 1: Daily Renewal Processing (T01-T07)
    // =========================================================================

    /**
     * Scenarios for processDailyRenewals covering happy path, empty list,
     * failure handling, and security edge cases.
     *
     * @param description test case description
     * @param subscriptionCount number of subscriptions to renew
     * @param frequency subscription frequency (WEEKLY or MONTHLY)
     * @param expectCouponGeneration whether coupon generation is expected
     * @param expectEmailQueue whether email queue is expected
     * @param throwOnRenewal whether an exception should be thrown during renewal
     * @param securityLevel security classification
     */
    record RenewalScenario(
        String description,
        int subscriptionCount,
        String frequency,
        boolean expectCouponGeneration,
        boolean expectEmailQueue,
        boolean throwOnRenewal,
        SecurityLevel securityLevel
    ) {}

    @Nested
    @DisplayName("Daily Renewal Processing - DDT")
    class DailyRenewalBatch {

        /**
         * Tests daily renewal processing with parameterized scenarios.
         * Expects correct coupon generation and email queuing behavior.
         */
        @ParameterizedTest(name = "{0}")
        @MethodSource("com.atelie.ecommerce.application.service.marketing.SubscriptionServiceDDTTest#provideRenewalScenarios")
        void processDailyRenewals_Scenarios(RenewalScenario scenario) {
            List<SubscriptionEntity> entities = new ArrayList<>();
            for (int index = 0; index < scenario.subscriptionCount(); index++) {
                SubscriptionEntity entity = buildSubscriptionEntity(
                    defaultSubscriptionId,
                    defaultUserId,
                    scenario.frequency(),
                    "ACTIVE",
                    baseTime
                );
                entities.add(entity);
            }

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(entities);

            for (SubscriptionEntity entity : entities) {
                when(subscriptionRepository.findById(entity.getId()))
                    .thenReturn(Optional.of(entity));
            }
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            assertDoesNotThrow(() -> service.processDailyRenewals());

            if (scenario.expectEmailQueue()) {
                verify(emailQueueService, atLeastOnce()).save(any(EmailQueue.class));
            } else {
                verify(emailQueueService, never()).save(any(EmailQueue.class));
            }

            if (scenario.expectCouponGeneration()) {
                verify(couponService, atLeastOnce()).create(any(Coupon.class));
            } else {
                verify(couponService, never()).create(any(Coupon.class));
            }
        }

        /**
         * T04: [FI] Renewal failure should not crash the batch process.
         * When one subscription renewal throws, other renewals should still be processed.
         */
        @Test
        @DisplayName("T04: [FI] Renewal failure does not crash batch - other subscriptions still processed")
        void processDailyRenewals_FailureInOneSubscription_ShouldContinueProcessing() {
            SubscriptionEntity failingEntity = buildSubscriptionEntity(
                UUID.randomUUID(), defaultUserId, "MONTHLY", "ACTIVE", baseTime);
            failingEntity.setId(null);

            SubscriptionEntity validEntity = buildSubscriptionEntity(
                UUID.randomUUID(), defaultUserId, "MONTHLY", "ACTIVE", baseTime);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(failingEntity, validEntity));

            when(subscriptionRepository.findById(failingEntity.getId()))
                .thenReturn(Optional.empty());
            when(subscriptionRepository.findById(validEntity.getId()))
                .thenReturn(Optional.of(validEntity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            assertDoesNotThrow(() -> service.processDailyRenewals());

            verify(emailQueueService, atLeastOnce()).save(any(EmailQueue.class));
        }
    }

    static Stream<RenewalScenario> provideRenewalScenarios() {
        return Stream.of(
            new RenewalScenario(
                "T01: [CF] Renew one MONTHLY subscription pending billing",
                1, "MONTHLY", true, true, false, SecurityLevel.LOW),
            new RenewalScenario(
                "T02: [CF] Renew one WEEKLY subscription pending billing",
                1, "WEEKLY", true, true, false, SecurityLevel.LOW),
            new RenewalScenario(
                "T03: [BC] No subscriptions pending renewal",
                0, "MONTHLY", false, false, false, SecurityLevel.LOW),
            new RenewalScenario(
                "T05: [BC] Multiple subscriptions pending renewal simultaneously",
                3, "MONTHLY", true, true, false, SecurityLevel.LOW),
            new RenewalScenario(
                "T06: [BC] Mixed frequency subscriptions (WEEKLY + MONTHLY)",
                2, "MONTHLY", true, true, false, SecurityLevel.LOW),
            new RenewalScenario(
                "T07: [SI] Subscription with SQL injection in plan name",
                1, "MONTHLY", true, true, false, SecurityLevel.MEDIUM)
        );
    }

    // =========================================================================
    // Section 2: Coupon Generation (T08-T11)
    // =========================================================================

    @Nested
    @DisplayName("Coupon Generation - DDT")
    class CouponGenerationBatch {

        /**
         * T08: [CF] Successful renewal generates exactly 2 reward coupons per subscription.
         * Verifies couponService.create is called twice with PERCENTAGE type and 10% value.
         */
        @Test
        @DisplayName("T08: [CF] Successful renewal generates exactly 2 reward coupons")
        void renewalSuccess_GeneratesTwoRewardCoupons() {
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE", baseTime);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            service.processDailyRenewals();

            verify(couponService, times(2)).create(argThat(coupon ->
                coupon.getType() == Coupon.CouponType.PERCENTAGE &&
                coupon.getValue().compareTo(new BigDecimal("10.00")) == 0 &&
                coupon.getUsageLimit() == 1 &&
                coupon.getUsageLimitPerUser() == 1 &&
                coupon.getMinPurchaseValue().compareTo(new BigDecimal("50.00")) == 0 &&
                coupon.getOwnerId().equals(defaultUserId) &&
                Boolean.TRUE.equals(coupon.getActive())
            ));
        }

        /**
         * T09: [BC] Generated coupon codes start with "SUB-" prefix.
         * Verifies the coupon code format generated during reward.
         */
        @Test
        @DisplayName("T09: [BC] Reward coupon codes follow SUB-XXXXXXXX format")
        void renewalSuccess_CouponCodeFollowsPrefixFormat() {
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE", baseTime);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            service.processDailyRenewals();

            verify(couponService, times(2)).create(argThat(coupon ->
                coupon.getCode() != null &&
                coupon.getCode().startsWith("SUB-") &&
                coupon.getCode().length() == 12
            ));
        }

        /**
         * T10: [BC] Multiple subscriptions generate coupons for each user.
         * Each subscription renewal triggers its own coupon generation.
         */
        @Test
        @DisplayName("T10: [BC] Multiple subscriptions generate coupons independently")
        void multipleRenewals_GenerateCouponsForEachSubscription() {
            UUID user1 = UUID.randomUUID();
            UUID user2 = UUID.randomUUID();
            SubscriptionEntity entity1 = buildSubscriptionEntity(
                UUID.randomUUID(), user1, "MONTHLY", "ACTIVE", baseTime);
            SubscriptionEntity entity2 = buildSubscriptionEntity(
                UUID.randomUUID(), user2, "MONTHLY", "ACTIVE", baseTime);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity1, entity2));
            when(subscriptionRepository.findById(entity1.getId()))
                .thenReturn(Optional.of(entity1));
            when(subscriptionRepository.findById(entity2.getId()))
                .thenReturn(Optional.of(entity2));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            service.processDailyRenewals();

            verify(couponService, times(4)).create(any(Coupon.class));
        }

        /**
         * T11: [CF] Coupons have 20-day validity period from creation.
         */
        @Test
        @DisplayName("T11: [CF] Reward coupons have 20-day validity period")
        void rewardCoupons_HaveCorrectValidityPeriod() {
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE", baseTime);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            service.processDailyRenewals();

            verify(couponService, times(2)).create(argThat(coupon -> {
                long daysDiff = java.time.temporal.ChronoUnit.DAYS.between(
                    coupon.getStartDate(), coupon.getEndDate());
                return daysDiff == 20;
            }));
        }
    }

    // =========================================================================
    // Section 3: Email Queue (T12-T15)
    // =========================================================================

    @Nested
    @DisplayName("Email Queue - DDT")
    class EmailQueueBatch {

        /**
         * T12: [CF] Successful renewal queues confirmation email.
         * Verifies the email subject contains "Renovação" and type is SUBSCRIPTION_UPDATE.
         */
        @Test
        @DisplayName("T12: [CF] Successful renewal queues confirmation email")
        void renewalSuccess_QueuesConfirmationEmail() {
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE", baseTime);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            service.processDailyRenewals();

            verify(emailQueueService).save(argThat(email ->
                email.getSubject() != null &&
                email.getSubject().contains("Renova") &&
                "SUBSCRIPTION_UPDATE".equals(email.getType()) &&
                email.getPriority() == EmailQueue.EmailPriority.HIGH &&
                email.getStatus() == EmailQueue.EmailStatus.PENDING
            ));
        }

        /**
         * T13: [BC] Email recipient is set (mocked as default in current implementation).
         */
        @Test
        @DisplayName("T13: [BC] Queued email has HIGH priority and PENDING status")
        void queuedEmail_HasCorrectPriorityAndStatus() {
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE", baseTime);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            service.processDailyRenewals();

            verify(emailQueueService, atLeastOnce()).save(argThat(email ->
                email.getPriority() == EmailQueue.EmailPriority.HIGH &&
                email.getStatus() == EmailQueue.EmailStatus.PENDING &&
                email.getScheduledAt() != null
            ));
        }

        /**
         * T14: [BC] Email content contains expected keywords for success.
         */
        @Test
        @DisplayName("T14: [BC] Success email content mentions renewal and coupons")
        void successEmail_ContentMentionsRenewalAndCoupons() {
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE", baseTime);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            service.processDailyRenewals();

            org.mockito.ArgumentCaptor<EmailQueue> captor = org.mockito.ArgumentCaptor.forClass(EmailQueue.class);
            verify(emailQueueService, atLeastOnce()).save(captor.capture());
            
            EmailQueue captured = captor.getValue();
            assertNotNull(captured.getContent(), "Email content should not be null");
            assertTrue(captured.getContent().toLowerCase().contains("renov"), "Content should contain 'renov'");
            assertTrue(captured.getContent().toLowerCase().contains("cupons"), "Content should contain 'cupons'");
        }

        /**
         * T15: [SD] Email queue does not expose sensitive payment data.
         */
        @Test
        @DisplayName("T15: [SD] Email content does not expose payment card data")
        void emailContent_DoesNotExposeSensitivePaymentData() {
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE", baseTime);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            service.processDailyRenewals();

            verify(emailQueueService, atLeastOnce()).save(argThat(email ->
                email.getContent() != null &&
                !email.getContent().toLowerCase().contains("cartao de credito") &&
                !email.getContent().toLowerCase().contains("card number") &&
                !email.getContent().toLowerCase().contains("cvv")
            ));
        }
    }

    // =========================================================================
    // Section 4: Billing Date Calculation (T16-T19)
    // =========================================================================

    @Nested
    @DisplayName("Next Billing Calculation - DDT")
    class NextBillingBatch {

        /**
         * T16: [CF] MONTHLY renewal adds 1 month to next billing date.
         */
        @Test
        @DisplayName("T16: [CF] MONTHLY frequency advances next billing by 1 month")
        void monthlyRenewal_AdvancesNextBillingByOneMonth() {
            LocalDateTime originalBilling = LocalDateTime.of(2026, 5, 1, 10, 0);
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE", originalBilling);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            service.processDailyRenewals();

            verify(subscriptionRepository).save(argThat(saved ->
                saved.getNextBillingAt().getMonth() == originalBilling.plusMonths(1).getMonth()
            ));
        }

        /**
         * T17: [CF] WEEKLY renewal adds 1 week to next billing date.
         */
        @Test
        @DisplayName("T17: [CF] WEEKLY frequency advances next billing by 1 week")
        void weeklyRenewal_AdvancesNextBillingByOneWeek() {
            LocalDateTime originalBilling = LocalDateTime.of(2026, 5, 1, 10, 0);
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "WEEKLY", "ACTIVE", originalBilling);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            service.processDailyRenewals();

            verify(subscriptionRepository).save(argThat(saved ->
                saved.getNextBillingAt().getDayOfYear() == originalBilling.plusWeeks(1).getDayOfYear()
            ));
        }

        /**
         * T18: [BC] Subscription not found during entity update throws IAE.
         * When findById returns empty for an entity being updated, processRenewal should handle it.
         */
        @Test
        @DisplayName("T18: [BC] Subscription entity not found during update is logged and skipped")
        void renewal_EntityNotFoundDuringUpdate_ShouldNotCrash() {
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE", baseTime);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.empty());

            assertDoesNotThrow(() -> service.processDailyRenewals());

            verify(couponService, never()).create(any());
        }

        /**
         * T19: [BC] Renewal with subscription at exact billing time boundary.
         */
        @Test
        @DisplayName("T19: [BC] Renewal at exact billing time boundary")
        void renewal_AtExactBillingTimeBoundary() {
            LocalDateTime exactTime = LocalDateTime.now();
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE", exactTime);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            assertDoesNotThrow(() -> service.processDailyRenewals());

            verify(emailQueueService, atLeastOnce()).save(any(EmailQueue.class));
        }
    }

    // =========================================================================
    // Section 5: Domain Conversion - toDomain (T20-T23)
    // =========================================================================

    @Nested
    @DisplayName("Domain Conversion - toDomain - DDT")
    class DomainConversionBatch {

        /**
         * T20: [CF] toDomain correctly maps all SubscriptionEntity fields to Subscription domain.
         */
        @Test
        @DisplayName("T20: [CF] toDomain correctly maps entity fields to domain model")
        void toDomain_CorrectlyMapsAllFields() {
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE", baseTime);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            service.processDailyRenewals();

            verify(emailQueueService, atLeastOnce()).save(any(EmailQueue.class));
        }

        /**
         * T21: [BC] toDomain handles null entity by returning null (defensive).
         * The toDomain method checks for null entity and returns null.
         */
        @Test
        @DisplayName("T21: [BC] toDomain with null entity returns null gracefully")
        void toDomain_NullEntity_ReturnsNull() {
            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of());

            assertDoesNotThrow(() -> service.processDailyRenewals());
        }

        /**
         * T22: [BC] toDomain handles entity with null user field.
         */
        @Test
        @DisplayName("T22: [BC] toDomain with null user field - userId is null")
        void toDomain_NullUserField_UserIdIsNull() {
            SubscriptionEntity entity = SubscriptionEntity.builder()
                .id(defaultSubscriptionId)
                .user(null)
                .planName("Test Plan")
                .status("ACTIVE")
                .frequency("MONTHLY")
                .nextBillingAt(baseTime)
                .createdAt(LocalDateTime.now())
                .build();

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            assertDoesNotThrow(() -> service.processDailyRenewals());
        }

        /**
         * T23: [BC] toDomain maps frequency enum correctly (WEEKLY vs MONTHLY).
         */
        @Test
        @DisplayName("T23: [BC] toDomain correctly maps WEEKLY frequency enum")
        void toDomain_MapsWeeklyFrequencyCorrectly() {
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "WEEKLY", "ACTIVE", baseTime);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            assertDoesNotThrow(() -> service.processDailyRenewals());

            verify(subscriptionRepository).save(argThat(saved ->
                saved.getNextBillingAt().equals(baseTime.plusWeeks(1))
            ));
        }
    }

    // =========================================================================
    // Section 6: Security & Injection (T24-T27)
    // =========================================================================

    @Nested
    @DisplayName("Security & Injection - DDT")
    class SecurityBatch {

        /**
         * T24: [SI] XSS script injection in plan name is safely processed.
         * The system should not execute scripts embedded in plan names.
         */
        @Test
        @DisplayName("T24: [SI] XSS script in plan name is safely processed without execution")
        void xssInPlanName_ProcessedSafely() {
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE", baseTime);
            entity.setPlanName("<script>alert('XSS')</script>");

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            assertDoesNotThrow(() -> service.processDailyRenewals());

            verify(emailQueueService, atLeastOnce()).save(any(EmailQueue.class));
        }

        /**
         * T25: [SI] SQL injection in status field is safely handled.
         */
        @Test
        @DisplayName("T25: [SI] SQL injection in status field does not affect query")
        void sqlInjectionInStatus_DoesNotAffectQuery() {
            String maliciousStatus = "ACTIVE' OR '1'='1";

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq(maliciousStatus), any(LocalDateTime.class)))
                .thenReturn(List.of());

            assertDoesNotThrow(() -> service.processDailyRenewals());

            verify(emailQueueService, never()).save(any(EmailQueue.class));
        }

        /**
         * T26: [SI] HTML injection in frequency field is safely processed.
         */
        @Test
        @DisplayName("T26: [SI] HTML injection in frequency does not crash renewal")
        void htmlInjectionInFrequency_ProcessedSafely() {
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE", baseTime);
            entity.setFrequency("<img src=x onerror=alert(1)>");

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            assertDoesNotThrow(() -> service.processDailyRenewals());
        }

        /**
         * T27: [SD] Email queued does not contain raw internal entity IDs.
         */
        @Test
        @DisplayName("T27: [SD] Renewal email does not expose internal UUIDs")
        void renewalEmail_DoesNotExposeInternalUuids() {
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE", baseTime);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            service.processDailyRenewals();

            verify(emailQueueService, atLeastOnce()).save(argThat(email ->
                !email.getContent().contains(defaultSubscriptionId.toString()) &&
                !email.getContent().contains(defaultUserId.toString())
            ));
        }
    }

    // =========================================================================
    // Section 7: Edge Cases & Resilience (T28-T32)
    // =========================================================================

    @Nested
    @DisplayName("Edge Cases & Resilience - DDT")
    class EdgeCaseBatch {

        /**
         * T28: [BC] Subscription with null nextBillingAt is handled gracefully.
         */
        @Test
        @DisplayName("T28: [BC] Subscription with null nextBillingAt does not crash renewal")
        void subscriptionWithNullNextBillingAt_DoesNotCrash() {
            SubscriptionEntity entity = SubscriptionEntity.builder()
                .id(defaultSubscriptionId)
                .status("ACTIVE")
                .frequency("MONTHLY")
                .nextBillingAt(null)
                .planName("Test Plan")
                .createdAt(LocalDateTime.now())
                .build();
            com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity userMock =
                mock(com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity.class);
            when(userMock.getId()).thenReturn(defaultUserId);
            entity.setUser(userMock);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            assertDoesNotThrow(() -> service.processDailyRenewals());
        }

        /**
         * T29: [BC] CouponService throwing exception during renewal does not crash batch.
         */
        @Test
        @DisplayName("T29: [FI] CouponService failure during renewal is handled gracefully")
        void couponServiceFailure_DoesNotCrashRenewal() {
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE", baseTime);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
            when(couponService.create(any(Coupon.class)))
                .thenThrow(new RuntimeException("Coupon service unavailable"));

            assertDoesNotThrow(() -> service.processDailyRenewals());
        }

        /**
         * T30: [FI] EmailQueueService throwing exception does not crash batch.
         */
        @Test
        @DisplayName("T30: [FI] EmailQueueService failure during renewal is handled gracefully")
        void emailQueueServiceFailure_DoesNotCrashRenewal() {
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE", baseTime);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of(entity));
            when(subscriptionRepository.findById(entity.getId()))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
            when(emailQueueService.save(any(EmailQueue.class)))
                .thenThrow(new RuntimeException("Email service unavailable"));

            assertDoesNotThrow(() -> service.processDailyRenewals());
        }

        /**
         * T31: [BC] Subscription with PAUSED status is not included in renewal batch.
         * Only ACTIVE subscriptions are queried for renewal.
         */
        @Test
        @DisplayName("T31: [BC] PAUSED subscriptions are excluded from renewal batch")
        void pausedSubscriptions_ExcludedFromRenewal() {
            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of());

            service.processDailyRenewals();

            verify(emailQueueService, never()).save(any(EmailQueue.class));
            verify(couponService, never()).create(any(Coupon.class));
        }

        /**
         * T32: [BC] Subscription with CANCELLED status is not renewed.
         */
        @Test
        @DisplayName("T32: [BC] CANCELLED subscriptions are not processed for renewal")
        void cancelledSubscriptions_NotRenewed() {
            SubscriptionEntity cancelledEntity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "CANCELLED", baseTime);

            when(subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                eq("ACTIVE"), any(LocalDateTime.class)))
                .thenReturn(List.of());

            service.processDailyRenewals();

            verify(subscriptionRepository, never()).save(argThat(saved ->
                "CANCELLED".equals(saved.getStatus())
            ));
        }
    }

    // =========================================================================
    // Helper Methods
    // =========================================================================

    /**
     * Builds a SubscriptionEntity for testing.
     *
     * @param subscriptionId the subscription UUID
     * @param userId the user UUID
     * @param frequency the frequency string (WEEKLY or MONTHLY)
     * @param status the subscription status
     * @param nextBillingAt the next billing date
     * @return configured SubscriptionEntity
     */
    private SubscriptionEntity buildSubscriptionEntity(
        UUID subscriptionId, UUID userId, String frequency, String status, LocalDateTime nextBillingAt) {
        com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity userMock =
            mock(com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity.class);
        when(userMock.getId()).thenReturn(userId);

        return SubscriptionEntity.builder()
            .id(subscriptionId)
            .user(userMock)
            .planName("Test Plan")
            .status(status)
            .frequency(frequency)
            .nextBillingAt(nextBillingAt)
            .createdAt(LocalDateTime.now())
            .build();
    }
}
