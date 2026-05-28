package com.atelie.ecommerce.application.service.affiliate.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateCreateRequest;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateUpdateRequest;
import com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService;
import com.atelie.ecommerce.application.service.auth.PasswordResetService;
import com.atelie.ecommerce.domain.affiliate.exception.AffiliateAlreadyExistsException;
import com.atelie.ecommerce.domain.affiliate.exception.AffiliateInvalidStatusException;
import com.atelie.ecommerce.domain.affiliate.exception.AffiliateNotFoundException;
import com.atelie.ecommerce.domain.affiliate.exception.AffiliateStatusNotAllowedException;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;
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

    @Mock
    private AffiliateCouponService affiliateCouponService;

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

@Test
@DisplayName("[FE] T45: Create affiliate with duplicate code should throw exception")
void createAffiliate_WithDuplicateCode_ShouldThrowException() {
UUID userId = UUID.randomUUID();
Affiliate affiliate = Affiliate.builder()
.userId(userId)
.name("Test")
.email("test@atelie.com")
.code("EXISTING")
.build();

when(affiliateRepository.existsByUserId(userId)).thenReturn(false);
when(affiliateRepository.existsByCode("EXISTING")).thenReturn(true);

assertThrows(AffiliateAlreadyExistsException.class, () -> affiliateService.create(affiliate));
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

@Test
@DisplayName("[FE] T47: Reinstate non-suspended affiliate should throw exception")
void reinstateAffiliate_WhenNotSuspended_ShouldThrowException() {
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
() -> affiliateService.reinstate(affiliateId));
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
        when(affiliateCouponService.createAffiliateCoupon(any(UUID.class), anyString(), any()))
                .thenReturn(AffiliateCoupon.builder()
                        .id(UUID.randomUUID())
                        .affiliateId(UUID.randomUUID())
                        .code("AFF123")
                        .discountPercentage(new BigDecimal("5.00"))
                        .active(true)
                        .usedCount(0)
                        .build());

        AffiliateCreateRequest request = new AffiliateCreateRequest(
                "Existing User", "existing@atelie.com", "12345678901", "AFF123",
                new BigDecimal("10.00"), BigDecimal.valueOf(5.00), "001", "1234", "56789",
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
        when(affiliateCouponService.createAffiliateCoupon(any(UUID.class), anyString(), any()))
                .thenReturn(AffiliateCoupon.builder()
                        .id(UUID.randomUUID())
                        .affiliateId(UUID.randomUUID())
                        .code("NEWAFF")
                        .discountPercentage(new BigDecimal("5.00"))
                        .active(true)
                        .usedCount(0)
                        .build());

        AffiliateCreateRequest request = new AffiliateCreateRequest(
                "New User", "new@atelie.com", "12345678901", "NEWAFF",
                new BigDecimal("10.00"), BigDecimal.valueOf(5.00), "001", "1234", "56789",
                "CHECKING", "pix@key");

        Affiliate result = affiliateService.createFullAffiliate(request);

        assertNotNull(result);
        assertEquals("NEWAFF", result.getCode());
        verify(userRepository).save(any(User.class));
}

@Test
@DisplayName("[BC] T46: Create full affiliate when email service fails should still succeed")
void createFullAffiliate_WhenEmailServiceFails_ShStillSucceed() {
User newUser = new User();
newUser.setId(UUID.randomUUID());
newUser.setName("New User");
newUser.setEmail("new@atelie.com");

when(userRepository.findByEmail("new@atelie.com")).thenReturn(Optional.empty());
when(userRepository.save(any(User.class))).thenReturn(newUser);
        when(affiliateRepository.save(any(Affiliate.class))).thenAnswer(i -> i.getArguments()[0]);
        when(affiliateCouponService.createAffiliateCoupon(any(UUID.class), anyString(), any()))
                .thenReturn(AffiliateCoupon.builder()
                        .id(UUID.randomUUID())
                        .affiliateId(UUID.randomUUID())
                        .code("NEWAFF")
                        .discountPercentage(new BigDecimal("5.00"))
                        .active(true)
                        .usedCount(0)
                        .build());
        doThrow(new RuntimeException("Email service failed"))
                .when(passwordResetService).requestAffiliateInvite(any(), any());

        AffiliateCreateRequest request = new AffiliateCreateRequest(
            "New User", "new@atelie.com", "12345678901", "NEWAFF",
            new BigDecimal("10.00"), BigDecimal.valueOf(5.00), "001", "1234", "56789",
            "CHECKING", "pix@key");

        Affiliate result = affiliateService.createFullAffiliate(request);

        assertNotNull(result);
        verify(passwordResetService).requestAffiliateInvite(any(), any());
}
}

@Nested
@DisplayName("Validate Access")
class ValidateAccess {

@ParameterizedTest
@MethodSource("provideValidateAccessScenarios")
@DisplayName("[DDT] {0}")
void validateAccessDDT(String description, AffiliateStatus status, String operation,
Class<? extends Throwable> expectedException) {
if (expectedException != null) {
assertThrows(expectedException, () -> affiliateService.validateAccess(status, operation));
} else {
assertDoesNotThrow(() -> affiliateService.validateAccess(status, operation));
}
}

static Stream<Arguments> provideValidateAccessScenarios() {
return Stream.of(
Arguments.of("T23 [FE]: Null status throws exception", null, "profile",
AffiliateNotFoundException.class),
Arguments.of("T24 [FE]: Rejected status throws exception", AffiliateStatus.REJECTED,
"profile", AffiliateStatusNotAllowedException.class),
Arguments.of("T25 [BC]: Pending cannot access metrics", AffiliateStatus.PENDING,
"metrics", AffiliateStatusNotAllowedException.class),
Arguments.of("T26 [BC]: Suspended cannot access metrics", AffiliateStatus.SUSPENDED,
"metrics", AffiliateStatusNotAllowedException.class),
Arguments.of("T27 [CF]: Approved can access metrics", AffiliateStatus.APPROVED,
"metrics", null),
Arguments.of("T28 [BC]: Pending cannot access coupon", AffiliateStatus.PENDING,
"coupon", AffiliateStatusNotAllowedException.class),
Arguments.of("T29 [BC]: Suspended cannot access coupon", AffiliateStatus.SUSPENDED,
"coupon", AffiliateStatusNotAllowedException.class),
Arguments.of("T30 [CF]: Approved can access coupon", AffiliateStatus.APPROVED,
"coupon", null),
Arguments.of("T31 [BC]: Rejected cannot access support", AffiliateStatus.REJECTED,
"support", AffiliateStatusNotAllowedException.class),
Arguments.of("T32 [CF]: Pending can access support", AffiliateStatus.PENDING,
"support", null),
Arguments.of("T33 [CF]: Approved can access support", AffiliateStatus.APPROVED,
"support", null),
Arguments.of("T34 [CF]: Suspended can access support", AffiliateStatus.SUSPENDED,
"support", null));
}
}

@Nested
@DisplayName("Find All Affiliates")
class FindAllAffiliates {

@Test
@DisplayName("[CF] T35: Find all affiliates should return page")
void findAll_Success() {
Pageable pageable = PageRequest.of(0, 10);
Page<Affiliate> expectedPage = new PageImpl<>(Collections.emptyList());
when(affiliateRepository.findAll(null, pageable)).thenReturn(expectedPage);

Page<Affiliate> result = affiliateService.findAll(null, pageable);

assertNotNull(result);
}

@Test
@DisplayName("[CF] T36: Find all affiliates by status should return filtered page")
void findAll_ByStatus() {
Pageable pageable = PageRequest.of(0, 10);
Page<Affiliate> expectedPage = new PageImpl<>(Collections.emptyList());
when(affiliateRepository.findAll("APPROVED", pageable)).thenReturn(expectedPage);

Page<Affiliate> result = affiliateService.findAll("APPROVED", pageable);

assertNotNull(result);
verify(affiliateRepository).findAll("APPROVED", pageable);
}
}

@Nested
@DisplayName("Update Commission Rate")
class UpdateCommissionRate {

@Test
@DisplayName("[CF] T37: Update commission rate should succeed")
void updateCommissionRate_Success() {
UUID affiliateId = UUID.randomUUID();
Affiliate affiliate = Affiliate.builder().id(affiliateId)
.commissionRate(new BigDecimal("10.00")).build();
when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.of(affiliate));
when(affiliateRepository.save(any(Affiliate.class))).thenAnswer(i -> i.getArguments()[0]);

affiliateService.updateCommissionRate(affiliateId, new BigDecimal("20.00"));

verify(affiliateRepository).save(any(Affiliate.class));
}

@Test
@DisplayName("[FE] T38: Update commission rate with invalid rate should throw exception")
void updateCommissionRate_InvalidRate() {
UUID affiliateId = UUID.randomUUID();
Affiliate affiliate = Affiliate.builder().id(affiliateId)
.commissionRate(new BigDecimal("10.00")).build();
when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.of(affiliate));

assertThrows(AffiliateInvalidStatusException.class,
() -> affiliateService.updateCommissionRate(affiliateId, new BigDecimal("60.00")));
}
}

@Nested
@DisplayName("Has Affiliate By User ID")
class HasAffiliateByUserId {

@Test
@DisplayName("[CF] T39: Has affiliate when user has affiliate")
void hasAffiliate_WhenExists_ShouldReturnTrue() {
UUID userId = UUID.randomUUID();
when(affiliateRepository.findByUserId(userId)).thenReturn(Optional.of(new Affiliate()));

boolean result = affiliateService.hasAffiliateByUserId(userId);

assertTrue(result);
}

@Test
@DisplayName("[CF] T40: Has affiliate when user has no affiliate")
void hasAffiliate_WhenNotExists_ShouldReturnFalse() {
UUID userId = UUID.randomUUID();
when(affiliateRepository.findByUserId(userId)).thenReturn(Optional.empty());

boolean result = affiliateService.hasAffiliateByUserId(userId);

assertFalse(result);
}
}

@Nested
@DisplayName("Get Document By User ID")
class GetDocumentByUserId {

@Test
@DisplayName("[CF] T41: Get document when user exists")
void getDocumentByUserId_WhenUserExists_ShouldReturnDocument() {
UUID userId = UUID.randomUUID();
User user = new User();
user.setDocument("123.456.789-00");
when(userRepository.findById(userId)).thenReturn(Optional.of(user));

String result = affiliateService.getDocumentByUserId(userId);

assertEquals("123.456.789-00", result);
}

@Test
@DisplayName("[BC] T42: Get document when user not found")
void getDocumentByUserId_WhenUserNotFound_ShouldReturnNull() {
UUID userId = UUID.randomUUID();
when(userRepository.findById(userId)).thenReturn(Optional.empty());

String result = affiliateService.getDocumentByUserId(userId);

assertNull(result);
}
}

@Nested
@DisplayName("Get Cellphone By User ID")
class GetCellphoneByUserId {

@Test
@DisplayName("[CF] T43: Get cellphone when user exists")
void getCellphoneByUserId_WhenUserExists_ShouldReturnCellphone() {
UUID userId = UUID.randomUUID();
User user = new User();
user.setCellphone("+5511999999999");
when(userRepository.findById(userId)).thenReturn(Optional.of(user));

String result = affiliateService.getCellphoneByUserId(userId);

assertEquals("+5511999999999", result);
}

@Test
@DisplayName("[BC] T44: Get cellphone when user not found")
void getCellphoneByUserId_WhenUserNotFound_ShouldReturnNull() {
UUID userId = UUID.randomUUID();
when(userRepository.findById(userId)).thenReturn(Optional.empty());

String result = affiliateService.getCellphoneByUserId(userId);

assertNull(result);
}
}
}
