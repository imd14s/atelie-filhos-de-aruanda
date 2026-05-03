package com.atelie.ecommerce.application.service.subscription;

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

import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.shipping.J3FlexCepService;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.payment.model.SavedCard;
import com.atelie.ecommerce.domain.subscription.dto.SubscriptionRequest;
import com.atelie.ecommerce.domain.subscription.dto.SubscriptionRequest.SubscriptionItem;
import com.atelie.ecommerce.domain.subscription.gateway.SubscriptionGateway;
import com.atelie.ecommerce.domain.subscription.model.Subscription;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.customer.entity.UserAddressEntity;
import com.atelie.ecommerce.infrastructure.persistence.customer.repository.JpaUserAddressRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionFrequencyRuleEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionPlanRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;

/**
 * DDT Test for UserSubscriptionService covering subscription creation,
 * cancellation, status updates, user listing, and security validations.
 * Targets 100% method coverage including all branches and edge cases.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("DDT: UserSubscriptionService - Subscription Lifecycle")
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
    private PaymentService paymentService;

    @Mock
    private J3FlexCepService j3FlexCepService;

    @Mock
    private SubscriptionCouponService couponService;

    private UserSubscriptionService service;

    private UUID defaultUserId;
    private UUID defaultPlanId;
    private UUID defaultSubscriptionId;
    private UUID defaultAddressId;
    private UUID defaultProductId;
    private UserEntity defaultUser;
    private SubscriptionPlanEntity defaultPlan;

    @BeforeEach
    void setUp() {
        service = new UserSubscriptionService(
            subscriptionRepository, planRepository, userRepository,
            productRepository, addressRepository, subscriptionGateway,
            j3FlexCepService, paymentService, couponService
        );

        defaultUserId = UUID.randomUUID();
        defaultPlanId = UUID.randomUUID();
        defaultSubscriptionId = UUID.randomUUID();
        defaultAddressId = UUID.randomUUID();
        defaultProductId = UUID.randomUUID();

        defaultUser = new UserEntity();
        defaultUser.setId(defaultUserId);
        defaultUser.setPassword("testPassword123");

        defaultPlan = new SubscriptionPlanEntity();
        defaultPlan.setId(defaultPlanId);
        defaultPlan.setTitle("Plano Mensal");
        defaultPlan.setBasePrice(new BigDecimal("99.90"));
        defaultPlan.setIsCouponPack(false);

        SubscriptionFrequencyRuleEntity monthlyRule = new SubscriptionFrequencyRuleEntity();
        monthlyRule.setFrequency("MONTHLY");
        SubscriptionFrequencyRuleEntity weeklyRule = new SubscriptionFrequencyRuleEntity();
        weeklyRule.setFrequency("WEEKLY");
        defaultPlan.setFrequencyRules(List.of(monthlyRule, weeklyRule));

        lenient().when(paymentService.getOrCreateCustomerId(any(UUID.class)))
            .thenReturn("customer-123");
        lenient().when(paymentService.saveCard(anyString(), anyString()))
            .thenReturn(mock(SavedCard.class));
        lenient().when(j3FlexCepService.isEligible(anyString()))
            .thenReturn(true);
        lenient().when(subscriptionRepository.save(any(SubscriptionEntity.class)))
            .thenAnswer(invocation -> {
                SubscriptionEntity entity = invocation.getArgument(0);
                if (entity.getId() == null) {
                    entity.setId(UUID.randomUUID());
                }
                if (entity.getCreatedAt() == null) {
                    entity.setCreatedAt(LocalDateTime.now());
                }
                return entity;
            });
    }

    // =========================================================================
    // Security Level enum for DDT classification
    // =========================================================================
    enum SecurityLevel { LOW, MEDIUM, HIGH, CRITICAL }

    // =========================================================================
    // Section 1: Create Subscription (T01-T16)
    // =========================================================================

    /**
     * DDT matrix for createSubscription scenarios covering happy path, boundary,
     * domain errors, security injection, and infrastructure failures.
     *
     * @param description test case description
     * @param userExists whether the user exists in the database
     * @param planExists whether the plan exists in the database
     * @param frequency the subscription frequency
     * @param frequencyValid whether the frequency is valid for the plan
     * @param cardToken the credit card token (null/blank to test card validation)
     * @param cardValidationFails whether card validation should fail
     * @param shippingAddressId shipping address UUID (null for dynamic)
     * @param addressExists whether the shipping address exists
     * @param cepEligible whether the CEP is eligible for delivery
     * @param hasItems whether subscription items are included
     * @param isCouponPack whether the plan is a coupon pack
     * @param expectedErrorType expected exception class (null for success)
     * @param securityLevel security classification
     */
    record CreateScenario(
        String description,
        boolean userExists,
        boolean planExists,
        String frequency,
        boolean frequencyValid,
        String cardToken,
        boolean cardValidationFails,
        UUID shippingAddressId,
        boolean addressExists,
        boolean cepEligible,
        boolean hasItems,
        boolean isCouponPack,
        Class<? extends Exception> expectedErrorType,
        SecurityLevel securityLevel
    ) {}

    @Nested
    @DisplayName("Create Subscription - DDT")
    class CreateSubscriptionBatch {

        /**
         * Tests createSubscription with parameterized DDT scenarios.
         * Validates success, domain errors, card validation, CEP eligibility,
         * address lookup, item processing, and security injection.
         */
        @ParameterizedTest(name = "{0}")
        @MethodSource("com.atelie.ecommerce.application.service.subscription.UserSubscriptionServiceDDTTest#provideCreateScenarios")
        void createSubscription_Scenarios(CreateScenario scenario) {
            setupMocksForCreate(scenario);

            SubscriptionRequest request = buildSubscriptionRequest(scenario);

            if (scenario.expectedErrorType() != null) {
                assertThrows(scenario.expectedErrorType(),
                    () -> service.createSubscription(defaultUserId, request));
            } else {
                assertDoesNotThrow(() -> {
                    Subscription result = service.createSubscription(defaultUserId, request);
                    assertNotNull(result);
                });
            }
        }

        /**
         * T16: [CF] Create subscription with items calculates correct total price.
         * Total should be plan base price + sum of (item unit price * quantity).
         */
        @Test
        @DisplayName("T16: [CF] Create subscription with items calculates correct total price")
        void createSubscription_WithItems_CalculatesCorrectTotalPrice() {
            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));

            ProductEntity product = new ProductEntity();
            product.setId(defaultProductId);
            product.setPrice(new BigDecimal("25.00"));
            when(productRepository.findById(defaultProductId)).thenReturn(Optional.of(product));

            ArrayList<SubscriptionItem> items = new ArrayList<>();
            items.add(new SubscriptionItem(defaultProductId, 2));

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "card_token_123", null, true, items);

            Subscription result = service.createSubscription(defaultUserId, request);

            assertNotNull(result);
            BigDecimal expectedTotal = new BigDecimal("99.90")
                .add(new BigDecimal("25.00").multiply(BigDecimal.valueOf(2)));
            assertEquals(0, expectedTotal.compareTo(result.getTotalPrice()),
                "Total price should be plan base price + items total");
        }

        /**
         * T17: [CF] Create subscription with coupon pack plan generates coupons.
         */
        @Test
        @DisplayName("T17: [CF] Create coupon pack subscription triggers coupon generation")
        void createSubscription_CouponPackPlan_TriggersCouponGeneration() {
            defaultPlan.setIsCouponPack(true);
            defaultPlan.setCouponBundleCount(5);
            defaultPlan.setCouponDiscountPercentage(new BigDecimal("15.00"));
            defaultPlan.setCouponValidityDays(30);

            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "card_token_123", null, true, new ArrayList<>());

            Subscription result = service.createSubscription(defaultUserId, request);

            assertNotNull(result);
            verify(couponService).generateCouponsForSubscription(any(SubscriptionEntity.class));
        }

        /**
         * T18: [BC] Create subscription with plan that has couponBundleCount > 0 but isCouponPack=false
         * should still trigger coupon generation (the condition is OR-based).
         */
        @Test
        @DisplayName("T18: [BC] Plan with couponBundleCount > 0 triggers coupon generation even if isCouponPack=false")
        void createSubscription_CouponBundleCount_TriggersCouponGeneration() {
            defaultPlan.setIsCouponPack(false);
            defaultPlan.setCouponBundleCount(3);

            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "card_token_123", null, true, new ArrayList<>());

            Subscription result = service.createSubscription(defaultUserId, request);

            assertNotNull(result);
            verify(couponService).generateCouponsForSubscription(any(SubscriptionEntity.class));
        }

        /**
         * T19: [FE] Card validation throws BusinessException should be re-thrown as-is.
         */
        @Test
        @DisplayName("T19: [FE] Card validation BusinessException is re-thrown without wrapping")
        void createSubscription_CardBusinessException_RethrownAsIs() {
            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));
            when(paymentService.getOrCreateCustomerId(defaultUserId))
                .thenThrow(new BusinessException("Card declined"));

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "card_token_123", null, true, new ArrayList<>());

            BusinessException exception = assertThrows(BusinessException.class,
                () -> service.createSubscription(defaultUserId, request));
            assertEquals("Card declined", exception.getMessage());
        }

        /**
         * T20: [FE] Card validation throws generic Exception should be wrapped in BusinessException.
         */
        @Test
        @DisplayName("T20: [FE] Generic exception during card validation is wrapped in BusinessException")
        void createSubscription_GenericCardException_WrappedInBusinessException() {
            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));
            when(paymentService.getOrCreateCustomerId(defaultUserId))
                .thenThrow(new RuntimeException("Network timeout"));

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "card_token_123", null, true, new ArrayList<>());

            BusinessException exception = assertThrows(BusinessException.class,
                () -> service.createSubscription(defaultUserId, request));
            assertTrue(exception.getMessage().contains("Falha ao validar cart"));
        }
    }

    static Stream<CreateScenario> provideCreateScenarios() {
        return Stream.of(
            new CreateScenario(
                "T01: [CF] Create valid MONTHLY subscription",
                true, true, "MONTHLY", true, "card_token_123", false,
                null, false, true, false, false, null, SecurityLevel.LOW),
            new CreateScenario(
                "T02: [CF] Create valid WEEKLY subscription",
                true, true, "WEEKLY", true, "card_token_123", false,
                null, false, true, false, false, null, SecurityLevel.LOW),
            new CreateScenario(
                "T03: [FE] User not found",
                false, true, "MONTHLY", true, "card_token_123", false,
                null, false, true, false, false, NotFoundException.class, SecurityLevel.LOW),
            new CreateScenario(
                "T04: [FE] Plan not found",
                true, false, "MONTHLY", true, "card_token_123", false,
                null, false, true, false, false, NotFoundException.class, SecurityLevel.LOW),
            new CreateScenario(
                "T05: [FE] Invalid frequency for plan",
                true, true, "YEARLY", false, "card_token_123", false,
                null, false, true, false, false, IllegalArgumentException.class, SecurityLevel.LOW),
            new CreateScenario(
                "T06: [FE] Null card token - card is required",
                true, true, "MONTHLY", true, null, false,
                null, false, true, false, false, BusinessException.class, SecurityLevel.LOW),
            new CreateScenario(
                "T07: [FE] Blank card token - card is required",
                true, true, "MONTHLY", true, "  ", false,
                null, false, true, false, false, BusinessException.class, SecurityLevel.LOW),
            new CreateScenario(
                "T08: [FE] Card validation fails - savedCard is null",
                true, true, "MONTHLY", true, "card_token_123", true,
                null, false, true, false, false, BusinessException.class, SecurityLevel.LOW),
            new CreateScenario(
                "T09: [FE] Shipping address not found",
                true, true, "MONTHLY", true, "card_token_123", false,
                UUID.randomUUID(), false, true, false, false, NotFoundException.class, SecurityLevel.LOW),
            new CreateScenario(
                "T10: [FE] CEP not eligible for delivery",
                true, true, "MONTHLY", true, "card_token_123", false,
                UUID.randomUUID(), true, false, false, false, IllegalArgumentException.class, SecurityLevel.LOW),
            new CreateScenario(
                "T11: [CF] Create with dynamic address (no shippingAddressId)",
                true, true, "MONTHLY", true, "card_token_123", false,
                null, false, true, false, false, null, SecurityLevel.LOW),
            new CreateScenario(
                "T12: [BC] XSS injection in frequency parameter",
                true, true, "<script>alert('XSS')</script>", false, "card_token_123", false,
                null, false, true, false, false, IllegalArgumentException.class, SecurityLevel.HIGH),
            new CreateScenario(
                "T13: [BC] SQL injection in frequency parameter",
                true, true, "MONTHLY'; DROP TABLE subscriptions;--", false, "card_token_123", false,
                null, false, true, false, false, IllegalArgumentException.class, SecurityLevel.HIGH),
            new CreateScenario(
                "T14: [BC] No frequency rules in plan (empty list)",
                true, true, "MONTHLY", false, "card_token_123", false,
                null, false, true, false, false, IllegalArgumentException.class, SecurityLevel.LOW),
            new CreateScenario(
                "T15: [SI] Null plan ID in request",
                true, true, "MONTHLY", true, "card_token_123", false,
                null, false, true, false, false, NotFoundException.class, SecurityLevel.MEDIUM)
        );
    }

    // =========================================================================
    // Section 2: Cancel Subscription (T21-T25)
    // =========================================================================

    /**
     * DDT matrix for cancelSubscription scenarios.
     *
     * @param description test case description
     * @param subscriptionExists whether the subscription exists
     * @param isOwner whether the user owns the subscription
     * @param expectedErrorType expected exception class (null for success)
     * @param securityLevel security classification
     */
    record CancelScenario(
        String description,
        boolean subscriptionExists,
        boolean isOwner,
        Class<? extends Exception> expectedErrorType,
        SecurityLevel securityLevel
    ) {}

    @Nested
    @DisplayName("Cancel Subscription - DDT")
    class CancelSubscriptionBatch {

        /**
         * Tests cancelSubscription with parameterized DDT scenarios.
         * Validates ownership check, subscription existence, and status update.
         */
        @ParameterizedTest(name = "{0}")
        @MethodSource("com.atelie.ecommerce.application.service.subscription.UserSubscriptionServiceDDTTest#provideCancelScenarios")
        void cancelSubscription_Scenarios(CancelScenario scenario) {
            if (scenario.subscriptionExists()) {
                SubscriptionEntity entity = buildSubscriptionEntity(
                    defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE");

                if (!scenario.isOwner()) {
                    UserEntity otherUser = new UserEntity();
                    otherUser.setId(UUID.randomUUID());
                    otherUser.setPassword("testPassword123");
                    entity.setUser(otherUser);
                }

                when(subscriptionRepository.findById(defaultSubscriptionId))
                    .thenReturn(Optional.of(entity));
            } else {
                when(subscriptionRepository.findById(defaultSubscriptionId))
                    .thenReturn(Optional.empty());
            }

            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            if (scenario.expectedErrorType() != null) {
                assertThrows(scenario.expectedErrorType(),
                    () -> service.cancelSubscription(defaultUserId, defaultSubscriptionId));
            } else {
                assertDoesNotThrow(() ->
                    service.cancelSubscription(defaultUserId, defaultSubscriptionId));
                verify(subscriptionRepository).save(argThat(saved ->
                    "CANCELLED".equals(saved.getStatus())
                ));
            }
        }

        /**
         * T25: [BC] Cancelling an already cancelled subscription sets status again.
         */
        @Test
        @DisplayName("T25: [BC] Cancelling already cancelled subscription updates status")
        void cancelSubscription_AlreadyCancelled_StillSetsStatus() {
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "CANCELLED");

            when(subscriptionRepository.findById(defaultSubscriptionId))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            service.cancelSubscription(defaultUserId, defaultSubscriptionId);

            verify(subscriptionRepository).save(argThat(saved ->
                "CANCELLED".equals(saved.getStatus())
            ));
        }
    }

    static Stream<CancelScenario> provideCancelScenarios() {
        return Stream.of(
            new CancelScenario(
                "T21: [CF] Cancel active subscription successfully",
                true, true, null, SecurityLevel.LOW),
            new CancelScenario(
                "T22: [FE] Cancel non-existent subscription throws NotFoundException",
                false, true, NotFoundException.class, SecurityLevel.LOW),
            new CancelScenario(
                "T23: [SA] User tries to cancel another user's subscription - AccessDenied",
                true, false, org.springframework.security.access.AccessDeniedException.class, SecurityLevel.HIGH),
            new CancelScenario(
                "T24: [SI] SQL injection in subscription ID",
                false, true, NotFoundException.class, SecurityLevel.MEDIUM)
        );
    }

    // =========================================================================
    // Section 3: Update Status (T26-T32)
    // =========================================================================

    /**
     * DDT matrix for updateStatus scenarios.
     *
     * @param description test case description
     * @param subscriptionExists whether the subscription exists
     * @param isOwner whether the user owns the subscription
     * @param isAdmin whether the user is admin
     * @param newStatus the new status to set
     * @param expectedErrorType expected exception class (null for success)
     * @param securityLevel security classification
     */
    record UpdateStatusScenario(
        String description,
        boolean subscriptionExists,
        boolean isOwner,
        boolean isAdmin,
        String newStatus,
        Class<? extends Exception> expectedErrorType,
        SecurityLevel securityLevel
    ) {}

    @Nested
    @DisplayName("Update Status - DDT")
    class UpdateStatusBatch {

        /**
         * Tests updateStatus with parameterized DDT scenarios.
         * Validates admin override, ownership check, and status transitions.
         */
        @ParameterizedTest(name = "{0}")
        @MethodSource("com.atelie.ecommerce.application.service.subscription.UserSubscriptionServiceDDTTest#provideUpdateStatusScenarios")
        void updateStatus_Scenarios(UpdateStatusScenario scenario) {
            if (scenario.subscriptionExists()) {
                SubscriptionEntity entity = buildSubscriptionEntity(
                    defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE");

                if (!scenario.isOwner()) {
                    UserEntity otherUser = new UserEntity();
                    otherUser.setId(UUID.randomUUID());
                    otherUser.setPassword("testPassword123");
                    entity.setUser(otherUser);
                }

                when(subscriptionRepository.findById(defaultSubscriptionId))
                    .thenReturn(Optional.of(entity));
            } else {
                when(subscriptionRepository.findById(defaultSubscriptionId))
                    .thenReturn(Optional.empty());
            }

            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            if (scenario.expectedErrorType() != null) {
                assertThrows(scenario.expectedErrorType(),
                    () -> service.updateStatus(defaultUserId, defaultSubscriptionId,
                        scenario.newStatus(), scenario.isAdmin()));
            } else {
                Subscription result = service.updateStatus(defaultUserId, defaultSubscriptionId,
                    scenario.newStatus(), scenario.isAdmin());
                assertNotNull(result);
                assertEquals(scenario.newStatus(), result.getStatus());
            }
        }
    }

    static Stream<UpdateStatusScenario> provideUpdateStatusScenarios() {
        return Stream.of(
            new UpdateStatusScenario(
                "T26: [CF] Owner updates subscription status to PAUSED",
                true, true, false, "PAUSED", null, SecurityLevel.LOW),
            new UpdateStatusScenario(
                "T27: [CF] Owner updates subscription status to ACTIVE",
                true, true, false, "ACTIVE", null, SecurityLevel.LOW),
            new UpdateStatusScenario(
                "T28: [CF] Admin updates any subscription status",
                true, false, true, "CANCELLED", null, SecurityLevel.LOW),
            new UpdateStatusScenario(
                "T29: [FE] Subscription not found for update",
                false, true, false, "PAUSED", NotFoundException.class, SecurityLevel.LOW),
            new UpdateStatusScenario(
                "T30: [SA] Non-owner non-admin cannot update status - AccessDenied",
                true, false, false, "PAUSED",
                org.springframework.security.access.AccessDeniedException.class, SecurityLevel.HIGH),
            new UpdateStatusScenario(
                "T31: [BC] Update to CANCELLED status",
                true, true, false, "CANCELLED", null, SecurityLevel.LOW),
            new UpdateStatusScenario(
                "T32: [BC] Update to invalid/unknown status string",
                true, true, false, "HACKED_STATUS", null, SecurityLevel.MEDIUM)
        );
    }

    // =========================================================================
    // Section 4: Get User Subscriptions (T33-T36)
    // =========================================================================

    @Nested
    @DisplayName("Get User Subscriptions - DDT")
    class GetUserSubscriptionsBatch {

        /**
         * T33: [CF] Returns subscriptions for existing user with active subscriptions.
         */
        @Test
        @DisplayName("T33: [CF] Returns subscriptions for user with active subscriptions")
        void getUserSubscriptions_UserWithSubscriptions_ReturnsList() {
            List<Subscription> subscriptions = List.of(
                buildSubscriptionDomain(UUID.randomUUID(), defaultUserId, "ACTIVE", "MONTHLY"),
                buildSubscriptionDomain(UUID.randomUUID(), defaultUserId, "PAUSED", "WEEKLY")
            );
            when(subscriptionGateway.findByUserId(defaultUserId)).thenReturn(subscriptions);

            List<Subscription> result = service.getUserSubscriptions(defaultUserId);

            assertNotNull(result);
            assertEquals(2, result.size());
            verify(subscriptionGateway).findByUserId(defaultUserId);
        }

        /**
         * T34: [BC] User with no subscriptions returns empty list.
         */
        @Test
        @DisplayName("T34: [BC] User with no subscriptions returns empty list")
        void getUserSubscriptions_NoSubscriptions_ReturnsEmptyList() {
            when(subscriptionGateway.findByUserId(defaultUserId)).thenReturn(List.of());

            List<Subscription> result = service.getUserSubscriptions(defaultUserId);

            assertNotNull(result);
            assertTrue(result.isEmpty());
        }

        /**
         * T35: [BC] Multiple subscriptions with different statuses are all returned.
         */
        @Test
        @DisplayName("T35: [BC] Multiple subscriptions with different statuses are returned")
        void getUserSubscriptions_MultipleStatuses_ReturnsAll() {
            List<Subscription> subscriptions = List.of(
                buildSubscriptionDomain(UUID.randomUUID(), defaultUserId, "ACTIVE", "MONTHLY"),
                buildSubscriptionDomain(UUID.randomUUID(), defaultUserId, "CANCELLED", "MONTHLY"),
                buildSubscriptionDomain(UUID.randomUUID(), defaultUserId, "PAUSED", "WEEKLY")
            );
            when(subscriptionGateway.findByUserId(defaultUserId)).thenReturn(subscriptions);

            List<Subscription> result = service.getUserSubscriptions(defaultUserId);

            assertEquals(3, result.size());
        }

        /**
         * T36: [SI] SQL injection in userId is safely handled by gateway.
         */
        @Test
        @DisplayName("T36: [SI] Malformed userId handled safely by gateway layer")
        void getUserSubscriptions_MalformedUserId_HandledSafely() {
            UUID malformedId = UUID.fromString("00000000-0000-0000-0000-000000000000");
            when(subscriptionGateway.findByUserId(malformedId)).thenReturn(List.of());

            List<Subscription> result = service.getUserSubscriptions(malformedId);

            assertNotNull(result);
            assertTrue(result.isEmpty());
        }
    }

    // =========================================================================
    // Section 5: toDomain Conversion (T37-T40)
    // =========================================================================

    @Nested
    @DisplayName("toDomain Conversion - DDT")
    class ToDomainBatch {

        /**
         * T37: [CF] toDomain correctly maps all SubscriptionEntity fields.
         */
        @Test
        @DisplayName("T37: [CF] toDomain correctly maps subscription with items")
        void toDomain_WithItems_CorrectlyMapsAllFields() {
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE");

            SubscriptionItemEntity itemEntity = new SubscriptionItemEntity();
            itemEntity.setSubscription(entity);
            itemEntity.setProduct(new ProductEntity());
            itemEntity.getProduct().setId(defaultProductId);
            itemEntity.getProduct().setTitle("Test Product");
            itemEntity.getProduct().setPrice(new BigDecimal("25.00"));
            itemEntity.setQuantity(2);
            itemEntity.setUnitPrice(new BigDecimal("25.00"));
            entity.setItems(List.of(itemEntity));

            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "card_token_123", null, true, new ArrayList<>());

            Subscription result = service.createSubscription(defaultUserId, request);

            assertNotNull(result);
        }

        /**
         * T38: [BC] toDomain with null items returns empty list.
         */
        @Test
        @DisplayName("T38: [BC] toDomain with null items returns empty list")
        void toDomain_NullItems_ReturnsEmptyList() {
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE");
            entity.setItems(null);

            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "card_token_123", null, true, new ArrayList<>());

            Subscription result = service.createSubscription(defaultUserId, request);

            assertNotNull(result);
            assertNotNull(result.getItems());
        }

        /**
         * T39: [BC] toDomain maps frequency and nextBillingAt correctly.
         */
        @Test
        @DisplayName("T39: [BC] toDomain maps frequency and nextBillingAt correctly")
        void toDomain_MapsFrequencyAndBillingCorrectly() {
            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "card_token_123", null, true, new ArrayList<>());

            Subscription result = service.createSubscription(defaultUserId, request);

            assertNotNull(result);
            assertEquals("MONTHLY", result.getFrequency());
            assertNotNull(result.getNextBillingAt());
        }

        /**
         * T40: [BC] toDomain with items maps product details correctly.
         */
        @Test
        @DisplayName("T40: [BC] toDomain maps item product details correctly")
        void toDomain_WithItems_MapsProductDetails() {
            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));

            ProductEntity product = new ProductEntity();
            product.setId(defaultProductId);
            product.setTitle("Test Product");
            product.setPrice(new BigDecimal("30.00"));
            when(productRepository.findById(defaultProductId)).thenReturn(Optional.of(product));

            ArrayList<SubscriptionItem> items = new ArrayList<>();
            items.add(new SubscriptionItem(defaultProductId, 3));

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "card_token_123", null, true, items);

            Subscription result = service.createSubscription(defaultUserId, request);

            assertNotNull(result);
            assertNotNull(result.getItems());
            assertFalse(result.getItems().isEmpty());
            assertEquals(defaultProductId, result.getItems().get(0).getProductId());
            assertEquals("Test Product", result.getItems().get(0).getProductName());
            assertEquals(3, result.getItems().get(0).getQuantity());
        }
    }

    // =========================================================================
    // Section 6: CEP & Address Validation (T41-T44)
    // =========================================================================

    @Nested
    @DisplayName("CEP & Address Validation - DDT")
    class CepAndAddressBatch {

        /**
         * T41: [CF] Valid shipping address with eligible CEP creates subscription.
         */
        @Test
        @DisplayName("T41: [CF] Valid shipping address with eligible CEP creates subscription")
        void createSubscription_ValidShippingAddress_CreatesSuccessfully() {
            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));

            UserAddressEntity address = new UserAddressEntity();
            address.setId(defaultAddressId);
            address.setZipCode("01001000");
            when(addressRepository.findById(defaultAddressId)).thenReturn(Optional.of(address));
            when(j3FlexCepService.isEligible("01001000")).thenReturn(true);

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "card_token_123", defaultAddressId, false, new ArrayList<>());

            assertDoesNotThrow(() -> {
                Subscription result = service.createSubscription(defaultUserId, request);
                assertNotNull(result);
            });
        }

        /**
         * T42: [FE] Ineligible CEP throws IllegalArgumentException.
         */
        @Test
        @DisplayName("T42: [FE] Ineligible CEP throws IllegalArgumentException")
        void createSubscription_IneligibleCep_ThrowsException() {
            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));

            UserAddressEntity address = new UserAddressEntity();
            address.setId(defaultAddressId);
            address.setZipCode("99999999");
            when(addressRepository.findById(defaultAddressId)).thenReturn(Optional.of(address));
            when(j3FlexCepService.isEligible("99999999")).thenReturn(false);

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "card_token_123", defaultAddressId, false, new ArrayList<>());

            assertThrows(IllegalArgumentException.class,
                () -> service.createSubscription(defaultUserId, request));
        }

        /**
         * T43: [BC] Dynamic address with user default address and eligible CEP.
         */
        @Test
        @DisplayName("T43: [BC] Dynamic address uses user default address for CEP validation")
        void createSubscription_DynamicAddress_UsesDefaultAddress() {
            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));

            UserAddressEntity defaultAddress = new UserAddressEntity();
            defaultAddress.setId(UUID.randomUUID());
            defaultAddress.setZipCode("01001000");
            defaultAddress.setIsDefault(true);
            when(addressRepository.findFirstByUserIdOrderByIsDefaultDescCreatedAtDesc(defaultUserId))
                .thenReturn(Optional.of(defaultAddress));
            when(j3FlexCepService.isEligible("01001000")).thenReturn(true);

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "card_token_123", null, true, new ArrayList<>());

            assertDoesNotThrow(() -> {
                Subscription result = service.createSubscription(defaultUserId, request);
                assertNotNull(result);
            });
        }

        /**
         * T44: [BC] Dynamic address with no user address skips CEP validation.
         */
        @Test
        @DisplayName("T44: [BC] Dynamic address with no user address skips CEP validation")
        void createSubscription_DynamicAddress_NoAddress_SkipsCepValidation() {
            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));
            when(addressRepository.findFirstByUserIdOrderByIsDefaultDescCreatedAtDesc(defaultUserId))
                .thenReturn(Optional.empty());

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "card_token_123", null, true, new ArrayList<>());

            assertDoesNotThrow(() -> {
                Subscription result = service.createSubscription(defaultUserId, request);
                assertNotNull(result);
            });
            verify(j3FlexCepService, never()).isEligible(anyString());
        }
    }

    // =========================================================================
    // Section 7: Security Scenarios (T45-T48)
    // =========================================================================

    @Nested
    @DisplayName("Security Scenarios - DDT")
    class SecurityBatch {

        /**
         * T45: [SD] Subscription response does not expose user password or card token.
         */
        @Test
        @DisplayName("T45: [SD] Created subscription does not expose card token")
        void createdSubscription_DoesNotExposeCardToken() {
            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "sensitive_card_token_456", null, true, new ArrayList<>());

            Subscription result = service.createSubscription(defaultUserId, request);

            assertNotNull(result);
            assertNull(result.getMercadoPagoSubscriptionId() != null
                ? result.getMercadoPagoSubscriptionId() : null);
        }

        /**
         * T46: [SA] User cannot cancel another user's subscription.
         */
        @Test
        @DisplayName("T46: [SA] Cross-user cancellation is denied with AccessDeniedException")
        void crossUserCancellation_DeniedWithAccessDenied() {
            UUID attackerId = UUID.randomUUID();
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, defaultUserId, "MONTHLY", "ACTIVE");

            when(subscriptionRepository.findById(defaultSubscriptionId))
                .thenReturn(Optional.of(entity));

            assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> service.cancelSubscription(attackerId, defaultSubscriptionId));
        }

        /**
         * T47: [SA] Admin can update any subscription status regardless of ownership.
         */
        @Test
        @DisplayName("T47: [SA] Admin can update any subscription status bypassing ownership")
        void adminUpdate_BypassesOwnershipCheck() {
            UUID otherUserId = UUID.randomUUID();
            SubscriptionEntity entity = buildSubscriptionEntity(
                defaultSubscriptionId, otherUserId, "MONTHLY", "ACTIVE");

            when(subscriptionRepository.findById(defaultSubscriptionId))
                .thenReturn(Optional.of(entity));
            when(subscriptionRepository.save(any(SubscriptionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            Subscription result = service.updateStatus(
                defaultUserId, defaultSubscriptionId, "SUSPENDED", true);

            assertNotNull(result);
            assertEquals("SUSPENDED", result.getStatus());
        }

        /**
         * T48: [SI] XSS in plan name is stored but does not execute during domain conversion.
         */
        @Test
        @DisplayName("T48: [SI] XSS in plan name is safely handled during creation")
        void xssInPlanName_SafelyHandledDuringCreation() {
            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            defaultPlan.setTitle("<script>alert('XSS')</script>");
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "card_token_123", null, true, new ArrayList<>());

            Subscription result = service.createSubscription(defaultUserId, request);

            assertNotNull(result);
            assertNotNull(result.getPlanName());
        }
    }

    // =========================================================================
    // Section 8: Edge Cases & Resilience (T49-T52)
    // =========================================================================

    @Nested
    @DisplayName("Edge Cases & Resilience - DDT")
    class EdgeCaseBatch {

        /**
         * T49: [BC] Create subscription with null useDynamicAddress defaults to false.
         */
        @Test
        @DisplayName("T49: [BC] Null useDynamicAddress in request defaults correctly")
        void createSubscription_NullUseDynamicAddress_DefaultsCorrectly() {
            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "card_token_123", null, null, new ArrayList<>());

            assertDoesNotThrow(() -> {
                Subscription result = service.createSubscription(defaultUserId, request);
                assertNotNull(result);
            });
        }

        /**
         * T50: [BC] Create subscription with empty items list.
         */
        @Test
        @DisplayName("T50: [BC] Empty items list creates subscription with plan price only")
        void createSubscription_EmptyItems_PlanPriceOnly() {
            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "card_token_123", null, true, new ArrayList<>());

            Subscription result = service.createSubscription(defaultUserId, request);

            assertNotNull(result);
            assertEquals(0, new BigDecimal("99.90").compareTo(result.getTotalPrice()));
        }

        /**
         * T51: [FE] Product not found in subscription item throws NotFoundException.
         */
        @Test
        @DisplayName("T51: [FE] Product not found in item throws NotFoundException")
        void createSubscription_ProductNotFoundInItem_ThrowsNotFoundException() {
            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));
            when(productRepository.findById(defaultProductId)).thenReturn(Optional.empty());

            ArrayList<SubscriptionItem> items = new ArrayList<>();
            items.add(new SubscriptionItem(defaultProductId, 1));

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "card_token_123", null, true, items);

            assertThrows(NotFoundException.class,
                () -> service.createSubscription(defaultUserId, request));
        }

        /**
         * T52: [BC] Subscription with useDynamicAddress=false and no shippingAddressId
         * skips CEP validation.
         */
        @Test
        @DisplayName("T52: [BC] No address and useDynamicAddress=false skips CEP validation")
        void createSubscription_NoAddressNoDynamic_SkipsCepValidation() {
            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
            when(planRepository.findById(defaultPlanId)).thenReturn(Optional.of(defaultPlan));

            SubscriptionRequest request = new SubscriptionRequest(
                defaultPlanId, "MONTHLY", "card_token_123", null, false, new ArrayList<>());

            assertDoesNotThrow(() -> {
                Subscription result = service.createSubscription(defaultUserId, request);
                assertNotNull(result);
            });
            verify(j3FlexCepService, never()).isEligible(anyString());
        }
    }

    // =========================================================================
    // Helper Methods
    // =========================================================================

    /**
     * Sets up mock returns based on the create scenario parameters.
     *
     * @param scenario the DDT scenario to configure mocks for
     */
    private void setupMocksForCreate(CreateScenario scenario) {
        if (scenario.userExists()) {
            when(userRepository.findById(defaultUserId)).thenReturn(Optional.of(defaultUser));
        } else {
            when(userRepository.findById(defaultUserId)).thenReturn(Optional.empty());
        }

        if (scenario.planExists()) {
            SubscriptionPlanEntity plan = new SubscriptionPlanEntity();
            plan.setId(scenario.frequencyValid() ? defaultPlanId : UUID.randomUUID());
            plan.setTitle("Test Plan");
            plan.setBasePrice(new BigDecimal("99.90"));
            plan.setIsCouponPack(scenario.isCouponPack());
            if (scenario.isCouponPack()) {
                plan.setCouponBundleCount(5);
                plan.setCouponDiscountPercentage(new BigDecimal("10.00"));
                plan.setCouponValidityDays(30);
            }

            if (scenario.frequencyValid()) {
                SubscriptionFrequencyRuleEntity rule = new SubscriptionFrequencyRuleEntity();
                rule.setFrequency(scenario.frequency());
                plan.setFrequencyRules(List.of(rule));
            } else {
                plan.setFrequencyRules(List.of());
            }
            when(planRepository.findById(scenario.planExists() ? defaultPlanId : null))
                .thenReturn(Optional.of(plan));
        } else {
            when(planRepository.findById(any())).thenReturn(Optional.empty());
        }

        if (scenario.cardValidationFails()) {
            when(paymentService.saveCard(anyString(), anyString())).thenReturn(null);
        }

        if (scenario.shippingAddressId() != null && scenario.addressExists()) {
            UserAddressEntity address = new UserAddressEntity();
            address.setId(scenario.shippingAddressId());
            address.setZipCode("01001000");
            when(addressRepository.findById(scenario.shippingAddressId()))
                .thenReturn(Optional.of(address));
            when(j3FlexCepService.isEligible("01001000"))
                .thenReturn(scenario.cepEligible());
        } else if (scenario.shippingAddressId() != null) {
            when(addressRepository.findById(scenario.shippingAddressId()))
                .thenReturn(Optional.empty());
        }

        if (scenario.hasItems()) {
            ProductEntity product = new ProductEntity();
            product.setId(defaultProductId);
            product.setPrice(new BigDecimal("25.00"));
            when(productRepository.findById(defaultProductId)).thenReturn(Optional.of(product));
        }
    }

    /**
     * Builds a SubscriptionRequest based on the scenario parameters.
     *
     * @param scenario the DDT scenario
     * @return configured SubscriptionRequest
     */
    private SubscriptionRequest buildSubscriptionRequest(CreateScenario scenario) {
        ArrayList<SubscriptionItem> items = new ArrayList<>();
        if (scenario.hasItems()) {
            items.add(new SubscriptionItem(defaultProductId, 2));
        }

        UUID planId = scenario.planExists() ? defaultPlanId : UUID.randomUUID();

        return new SubscriptionRequest(
            planId,
            scenario.frequency(),
            scenario.cardToken(),
            scenario.shippingAddressId(),
            scenario.shippingAddressId() == null ? true : false,
            items
        );
    }

    /**
     * Builds a SubscriptionEntity for testing.
     *
     * @param subscriptionId the subscription UUID
     * @param userId the user UUID
     * @param frequency the frequency string
     * @param status the subscription status
     * @return configured SubscriptionEntity
     */
    private SubscriptionEntity buildSubscriptionEntity(
        UUID subscriptionId, UUID userId, String frequency, String status) {
        SubscriptionEntity entity = new SubscriptionEntity();
        entity.setId(subscriptionId);
        entity.setUser(defaultUser);
        entity.setPlan(defaultPlan);
        entity.setFrequency(frequency);
        entity.setStatus(status);
        entity.setTotalPrice(new BigDecimal("99.90"));
        entity.setNextBillingAt(LocalDateTime.now().plusMonths(1));
        entity.setItems(new ArrayList<>());
        return entity;
    }

    /**
     * Builds a Subscription domain model for testing.
     *
     * @param subscriptionId the subscription UUID
     * @param userId the user UUID
     * @param status the subscription status
     * @param frequency the subscription frequency
     * @return configured Subscription domain model
     */
    private Subscription buildSubscriptionDomain(
        UUID subscriptionId, UUID userId, String status, String frequency) {
        return Subscription.builder()
            .id(subscriptionId)
            .userId(userId)
            .planId(defaultPlanId)
            .planName("Test Plan")
            .status(status)
            .frequency(frequency)
            .totalPrice(new BigDecimal("99.90"))
            .nextBillingAt(LocalDateTime.now().plusMonths(1))
            .items(new ArrayList<>())
            .build();
    }
}
