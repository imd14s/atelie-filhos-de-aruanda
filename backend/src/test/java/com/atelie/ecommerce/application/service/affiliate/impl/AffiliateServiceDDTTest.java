package com.atelie.ecommerce.application.service.affiliate.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateCreateRequest;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateUpdateRequest;
import com.atelie.ecommerce.application.service.auth.PasswordResetService;
import com.atelie.ecommerce.domain.affiliate.exception.AffiliateAlreadyExistsException;
import com.atelie.ecommerce.domain.affiliate.exception.AffiliateInvalidStatusException;
import com.atelie.ecommerce.domain.affiliate.exception.AffiliateNotFoundException;
import com.atelie.ecommerce.domain.affiliate.exception.AffiliateStatusNotAllowedException;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateRepository;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;

class AffiliateServiceDDTTest {

    @Mock
    private AffiliateRepository affiliateRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordResetService passwordResetService;

    @InjectMocks
    private AffiliateServiceImpl affiliateService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Nested
    @DisplayName("Create Affiliate")
    class CreateAffiliate {

        @Test
        @DisplayName("[CF] T01: Create affiliate with valid data should succeed")
        void createAffiliate_WithValidData_ShouldSucceed() {
            UUID userId = UUID.randomUUID();
            Affiliate affiliate = Affiliate.builder()
                    .id(UUID.randomUUID())
                    .userId(userId)
                    .name("Test Affiliate")
                    .email("test@atelie.com")
                    .code("TEST123")
                    .commissionRate(new BigDecimal("10.00"))
                    .build();

            when(affiliateRepository.existsByUserId(userId)).thenReturn(false);
            when(affiliateRepository.existsByCode("TEST123")).thenReturn(false);
            when(affiliateRepository.save(any(Affiliate.class))).thenReturn(affiliate);

            Affiliate result = affiliateService.create(affiliate);

            assertNotNull(result);
            assertEquals(AffiliateStatus.PENDING, result.getStatus());
            verify(affiliateRepository).save(any(Affiliate.class));
        }

        @Test
        @DisplayName("[FE] T02: Create affiliate with duplicate user should throw exception")
        void createAffiliate_WithDuplicateUser_ShouldThrowException() {
            Affiliate affiliate = Affiliate.builder()
                    .userId(UUID.randomUUID())
                    .name("Test")
                    .email("test@atelie.com")
                    .build();

            when(affiliateRepository.existsByUserId(any())).thenReturn(true);

            assertThrows(AffiliateAlreadyExistsException.class, () -> affiliateService.create(affiliate));
        }

        @Test
        @DisplayName("[FE] T03: Create affiliate with invalid commission rate should throw exception")
        void createAffiliate_WithInvalidCommissionRate_ShouldThrowException() {
            Affiliate affiliate = Affiliate.builder()
                    .userId(UUID.randomUUID())
                    .name("Test")
                    .email("test@atelie.com")
                    .code("TEST")
                    .commissionRate(new BigDecimal("60.00"))
                    .build();

            when(affiliateRepository.existsByUserId(any())).thenReturn(false);

            assertThrows(AffiliateInvalidStatusException.class, () -> affiliateService.create(affiliate));
        }

        @Test
        @DisplayName("[BC] T04: Create affiliate without code should generate code")
        void createAffiliate_WithoutCode_ShouldGenerateCode() {
            Affiliate affiliate = Affiliate.builder()
                    .userId(UUID.randomUUID())
                    .name("Test User")
                    .email("test@atelie.com")
                    .build();

            when(affiliateRepository.existsByUserId(any())).thenReturn(false);
            when(affiliateRepository.save(any(Affiliate.class))).thenAnswer(i -> i.getArguments()[0]);

            Affiliate result = affiliateService.create(affiliate);

            assertNotNull(result.getCode());
            assertFalse(result.getCode().isBlank());
        }
    }

    @Nested
    @DisplayName("Approve Affiliate")
    class ApproveAffiliate {

        @Test
        @DisplayName("[CF] T05: Approve pending affiliate should succeed")
        void approveAffiliate_WhenPending_ShouldApprove() {
            UUID affiliateId = UUID.randomUUID();
            Affiliate affiliate = Affiliate.builder()
                    .id(affiliateId)
                    .status(AffiliateStatus.PENDING)
                    .name("Test")
                    .email("test@atelie.com")
                    .code("TEST")
                    .build();

            when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.of(affiliate));
            when(affiliateRepository.save(any(Affiliate.class))).thenReturn(affiliate);

            Affiliate result = affiliateService.approve(affiliateId, new BigDecimal("10.00"));

            assertEquals(AffiliateStatus.APPROVED, result.getStatus());
            assertNotNull(result.getApprovedAt());
        }

        @Test
        @DisplayName("[FE] T06: Approve already approved affiliate should throw exception")
        void approveAffiliate_WhenAlreadyApproved_ShouldThrowException() {
            UUID affiliateId = UUID.randomUUID();
            Affiliate affiliate = Affiliate.builder()
                    .id(affiliateId)
                    .status(AffiliateStatus.APPROVED)
                    .name("Test")
                    .email("test@atelie.com")
                    .code("TEST")
                    .build();

            when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.of(affiliate));

            assertThrows(AffiliateInvalidStatusException.class,
                    () -> affiliateService.approve(affiliateId, new BigDecimal("10.00")));
        }

        @Test
        @DisplayName("[FE] T07: Approve with invalid commission rate should throw exception")
        void approveAffiliate_WithInvalidCommissionRate_ShouldThrowException() {
            UUID affiliateId = UUID.randomUUID();
            Affiliate affiliate = Affiliate.builder()
                    .id(affiliateId)
                    .status(AffiliateStatus.PENDING)
                    .name("Test")
                    .email("test@atelie.com")
                    .code("TEST")
                    .build();

            when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.of(affiliate));

            assertThrows(AffiliateInvalidStatusException.class,
                    () -> affiliateService.approve(affiliateId, new BigDecimal("60.00")));
        }
    }

    @Nested
    @DisplayName("Reject Affiliate")
    class RejectAffiliate {

        @Test
        @DisplayName("[CF] T08: Reject pending affiliate should succeed")
        void rejectAffiliate_WhenPending_ShouldReject() {
            UUID affiliateId = UUID.randomUUID();
            Affiliate affiliate = Affiliate.builder()
                    .id(affiliateId)
                    .status(AffiliateStatus.PENDING)
                    .name("Test")
                    .email("test@atelie.com")
                    .code("TEST")
                    .build();

            when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.of(affiliate));
            when(affiliateRepository.save(any(Affiliate.class))).thenReturn(affiliate);

            Affiliate result = affiliateService.reject(affiliateId, "Incomplete documentation");

            assertEquals(AffiliateStatus.REJECTED, result.getStatus());
            assertNotNull(result.getRejectedAt());
            assertEquals("Incomplete documentation", result.getRejectionReason());
        }

        @Test
        @DisplayName("[FE] T09: Reject already rejected affiliate should throw exception")
        void rejectAffiliate_WhenAlreadyRejected_ShouldThrowException() {
            UUID affiliateId = UUID.randomUUID();
            Affiliate affiliate = Affiliate.builder()
                    .id(affiliateId)
                    .status(AffiliateStatus.REJECTED)
                    .name("Test")
                    .email("test@atelie.com")
                    .code("TEST")
                    .build();

            when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.of(affiliate));

            assertThrows(AffiliateInvalidStatusException.class,
                    () -> affiliateService.reject(affiliateId, "Reason"));
        }
    }

    @Nested
    @DisplayName("Suspend and Reinstate Affiliate")
    class SuspendReinstateAffiliate {

        @Test
        @DisplayName("[CF] T10: Suspend approved affiliate should succeed")
        void suspendAffiliate_WhenApproved_ShouldSuspend() {
            UUID affiliateId = UUID.randomUUID();
            Affiliate affiliate = Affiliate.builder()
                    .id(affiliateId)
                    .status(AffiliateStatus.APPROVED)
                    .name("Test")
                    .email("test@atelie.com")
                    .code("TEST")
                    .build();

            when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.of(affiliate));
            when(affiliateRepository.save(any(Affiliate.class))).thenReturn(affiliate);

            Affiliate result = affiliateService.suspend(affiliateId, "Terms violation");

            assertEquals(AffiliateStatus.SUSPENDED, result.getStatus());
            assertNotNull(result.getSuspendedAt());
            assertEquals("Terms violation", result.getSuspensionReason());
        }

        @Test
        @DisplayName("[CF] T11: Reinstate suspended affiliate should succeed")
        void reinstateAffiliate_WhenSuspended_ShouldReinstate() {
            UUID affiliateId = UUID.randomUUID();
            Affiliate affiliate = Affiliate.builder()
                    .id(affiliateId)
                    .status(AffiliateStatus.SUSPENDED)
                    .name("Test")
                    .email("test@atelie.com")
                    .code("TEST")
                    .build();

            when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.of(affiliate));
            when(affiliateRepository.save(any(Affiliate.class))).thenReturn(affiliate);

            Affiliate result = affiliateService.reinstate(affiliateId);

            assertEquals(AffiliateStatus.APPROVED, result.getStatus());
            assertNull(result.getSuspendedAt());
            assertNull(result.getSuspensionReason());
        }

        @Test
        @DisplayName("[FE] T12: Suspend pending affiliate should throw exception")
        void suspendAffiliate_WhenPending_ShouldThrowException() {
            UUID affiliateId = UUID.randomUUID();
            Affiliate affiliate = Affiliate.builder()
                    .id(affiliateId)
                    .status(AffiliateStatus.PENDING)
                    .name("Test")
                    .email("test@atelie.com")
                    .code("TEST")
                    .build();

            when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.of(affiliate));

            assertThrows(AffiliateInvalidStatusException.class,
                    () -> affiliateService.suspend(affiliateId, "Reason"));
        }
    }

    @Nested
    @DisplayName("Find Affiliate")
    class FindAffiliate {

        @Test
        @DisplayName("[CF] T13: Find affiliate by ID should return affiliate")
        void findById_WhenExists_ShouldReturnAffiliate() {
            UUID affiliateId = UUID.randomUUID();
            Affiliate affiliate = Affiliate.builder()
                    .id(affiliateId)
                    .name("Test")
                    .email("test@atelie.com")
                    .code("TEST")
                    .status(AffiliateStatus.APPROVED)
                    .build();

            when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.of(affiliate));

            Affiliate result = affiliateService.findById(affiliateId);

            assertNotNull(result);
            assertEquals(affiliateId, result.getId());
        }

        @Test
        @DisplayName("[FE] T14: Find affiliate by ID when not exists should throw exception")
        void findById_WhenNotExists_ShouldThrowException() {
            UUID affiliateId = UUID.randomUUID();
            when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.empty());

            assertThrows(AffiliateNotFoundException.class, () -> affiliateService.findById(affiliateId));
        }

        @Test
        @DisplayName("[CF] T15: Find affiliate by user ID should return affiliate")
        void findByUserId_WhenExists_ShouldReturnAffiliate() {
            UUID userId = UUID.randomUUID();
            Affiliate affiliate = Affiliate.builder()
                    .userId(userId)
                    .name("Test")
                    .email("test@atelie.com")
                    .code("TEST")
                    .status(AffiliateStatus.APPROVED)
                    .build();

            when(affiliateRepository.findByUserId(userId)).thenReturn(Optional.of(affiliate));

            Affiliate result = affiliateService.findByUserId(userId);

            assertNotNull(result);
            assertEquals(userId, result.getUserId());
        }

        @Test
        @DisplayName("[FE] T16: Find affiliate by user ID when not affiliate should throw exception")
        void findByUserId_WhenNotAffiliate_ShouldThrowException() {
            UUID userId = UUID.randomUUID();
            when(affiliateRepository.findByUserId(userId)).thenReturn(Optional.empty());

            assertThrows(AffiliateStatusNotAllowedException.class,
                    () -> affiliateService.findByUserId(userId));
        }

        @Test
        @DisplayName("[CF] T17: Find affiliate by code should return affiliate")
        void findByCode_WhenExists_ShouldReturnAffiliate() {
            String code = "AFF123";
            Affiliate affiliate = Affiliate.builder()
                    .code(code)
                    .name("Test")
                    .email("test@atelie.com")
                    .status(AffiliateStatus.APPROVED)
                    .build();

            when(affiliateRepository.findByCode(code)).thenReturn(Optional.of(affiliate));

            Affiliate result = affiliateService.findByCode(code);

            assertNotNull(result);
            assertEquals(code, result.getCode());
        }

        @Test
        @DisplayName("[FE] T18: Find affiliate by code when not exists should throw exception")
        void findByCode_WhenNotExists_ShouldThrowException() {
            String code = "INVALID";
            when(affiliateRepository.findByCode(code)).thenReturn(Optional.empty());

            assertThrows(AffiliateNotFoundException.class, () -> affiliateService.findByCode(code));
        }
    }

    @Nested
    @DisplayName("Update Affiliate")
    class UpdateAffiliate {

        @Test
        @DisplayName("[CF] T19: Update affiliate with valid data should succeed")
        void updateAffiliate_WithValidData_ShouldSucceed() {
            UUID affiliateId = UUID.randomUUID();
            Affiliate affiliate = Affiliate.builder()
                    .id(affiliateId)
                    .name("Old Name")
                    .email("old@atelie.com")
                    .code("OLD")
                    .status(AffiliateStatus.APPROVED)
                    .commissionRate(new BigDecimal("10.00"))
                    .build();

            when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.of(affiliate));
            when(affiliateRepository.save(any(Affiliate.class))).thenReturn(affiliate);
            
            User user = new User();
            user.setId(affiliate.getUserId());
            user.setName("Old Name");
            when(userRepository.findById(affiliate.getUserId())).thenReturn(Optional.of(user));

            AffiliateUpdateRequest request = new AffiliateUpdateRequest(
                    "New Name", null, null, null,
                    new BigDecimal("15.00"), null, null, null, null, null, null);

            Affiliate result = affiliateService.update(affiliateId, request);

            assertNotNull(result);
            assertEquals("New Name", result.getName());
            assertEquals(new BigDecimal("15.00"), result.getCommissionRate());
        }

        @Test
        @DisplayName("[FE] T20: Update affiliate with invalid commission rate should throw exception")
        void updateAffiliate_WithInvalidCommissionRate_ShouldThrowException() {
            UUID affiliateId = UUID.randomUUID();
            Affiliate affiliate = Affiliate.builder()
                    .id(affiliateId)
                    .name("Test")
                    .email("test@atelie.com")
                    .code("TEST")
                    .status(AffiliateStatus.APPROVED)
                    .build();

            when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.of(affiliate));

            AffiliateUpdateRequest request = new AffiliateUpdateRequest(
                    null, null, null, null,
                    new BigDecimal("60.00"), null, null, null, null, null, null);

            assertThrows(AffiliateInvalidStatusException.class,
                    () -> affiliateService.update(affiliateId, request));
        }
    }

    @Nested
    @DisplayName("Create Full Affiliate")
    class CreateFullAffiliate {

        @Test
        @DisplayName("[CF] T21: Create full affiliate with existing user should return approved")
        void createFullAffiliate_WithExistingUser_ShouldReturnApproved() {
            UUID userId = UUID.randomUUID();
            User existingUser = new User();
            existingUser.setId(userId);
            existingUser.setName("Existing User");
            existingUser.setEmail("existing@atelie.com");
            existingUser.setDocument("12345678901");
            existingUser.setDocumentType("CPF");

            when(userRepository.findByEmail("existing@atelie.com")).thenReturn(Optional.of(existingUser));
            when(userRepository.save(any(User.class))).thenReturn(existingUser);
            when(affiliateRepository.save(any(Affiliate.class))).thenAnswer(i -> i.getArguments()[0]);

            AffiliateCreateRequest request = new AffiliateCreateRequest(
                    "Existing User", "existing@atelie.com", "12345678901", "AFF123",
                    new BigDecimal("10.00"), "001", "1234", "56789",
                    "CHECKING", "pix@key");

            Affiliate result = affiliateService.createFullAffiliate(request);

            assertNotNull(result);
            assertEquals(AffiliateStatus.APPROVED, result.getStatus());
            assertEquals("AFF123", result.getCode());
        }

        @Test
        @DisplayName("[CF] T22: Create full affiliate with new user should create user and affiliate")
        void createFullAffiliate_WithNewUser_ShouldCreateUserAndAffiliate() {
            User newUser = new User();
            newUser.setId(UUID.randomUUID());
            newUser.setName("New User");
            newUser.setEmail("new@atelie.com");

            when(userRepository.findByEmail("new@atelie.com")).thenReturn(Optional.empty());
            when(userRepository.save(any(User.class))).thenReturn(newUser);
            when(affiliateRepository.save(any(Affiliate.class))).thenAnswer(i -> i.getArguments()[0]);

            AffiliateCreateRequest request = new AffiliateCreateRequest(
                    "New User", "new@atelie.com", "12345678901", "NEWAFF",
                    new BigDecimal("10.00"), "001", "1234", "56789",
                    "CHECKING", "pix@key");

            Affiliate result = affiliateService.createFullAffiliate(request);

            assertNotNull(result);
            assertEquals("NEWAFF", result.getCode());
            verify(userRepository).save(any(User.class));
        }
    }

    @Nested
    @DisplayName("Validate Access")
    class ValidateAccess {

        @Test
        @DisplayName("[FE] T23: Validate access with null status should throw exception")
        void validateAccess_WithNullStatus_ShouldThrowException() {
            assertThrows(AffiliateNotFoundException.class,
                    () -> affiliateService.validateAccess(null, "profile"));
        }

        @Test
        @DisplayName("[FE] T24: Validate access for rejected should throw exception")
        void validateAccess_WithRejected_ShouldThrowException() {
            assertThrows(AffiliateStatusNotAllowedException.class,
                    () -> affiliateService.validateAccess(AffiliateStatus.REJECTED, "profile"));
        }

        @Test
        @DisplayName("[BC] T25: Validate access for metrics should only allow approved")
        void validateAccess_ForMetrics_ShouldAllowOnlyApproved() {
            assertThrows(AffiliateStatusNotAllowedException.class,
                    () -> affiliateService.validateAccess(AffiliateStatus.PENDING, "metrics"));
            assertThrows(AffiliateStatusNotAllowedException.class,
                    () -> affiliateService.validateAccess(AffiliateStatus.SUSPENDED, "metrics"));
            assertDoesNotThrow(() ->
                    affiliateService.validateAccess(AffiliateStatus.APPROVED, "metrics"));
        }

        @Test
        @DisplayName("[BC] T26: Validate access for coupon should only allow approved")
        void validateAccess_ForCoupon_ShouldAllowOnlyApproved() {
            assertThrows(AffiliateStatusNotAllowedException.class,
                    () -> affiliateService.validateAccess(AffiliateStatus.PENDING, "coupon"));
            assertThrows(AffiliateStatusNotAllowedException.class,
                    () -> affiliateService.validateAccess(AffiliateStatus.SUSPENDED, "coupon"));
            assertDoesNotThrow(() ->
                    affiliateService.validateAccess(AffiliateStatus.APPROVED, "coupon"));
        }

        @Test
        @DisplayName("[BC] T27: Validate access for support should allow all except rejected")
        void validateAccess_ForSupport_ShouldAllowAllExceptRejected() {
            assertThrows(AffiliateStatusNotAllowedException.class,
                    () -> affiliateService.validateAccess(AffiliateStatus.REJECTED, "support"));
            assertDoesNotThrow(() ->
                    affiliateService.validateAccess(AffiliateStatus.PENDING, "support"));
            assertDoesNotThrow(() ->
                    affiliateService.validateAccess(AffiliateStatus.APPROVED, "support"));
            assertDoesNotThrow(() ->
                    affiliateService.validateAccess(AffiliateStatus.SUSPENDED, "support"));
        }
    }
}
