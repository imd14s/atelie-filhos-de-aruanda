package com.atelie.ecommerce.application.service.affiliate.impl;

import com.atelie.ecommerce.domain.affiliate.exception.AffiliateNotFoundException;
import com.atelie.ecommerce.domain.affiliate.exception.AffiliateStatusNotAllowedException;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AffiliateService - Validate Access Tests")
class AffiliateServiceValidateAccessTest {

    @Mock
    private AffiliateRepository affiliateRepository;

    private AffiliateServiceImpl affiliateService;

    @BeforeEach
    void setUp() {
        affiliateService = new AffiliateServiceImpl(
            affiliateRepository,
            null,
            null
        );
    }

    @Test
    @DisplayName("validateAccess: Should throw AffiliateNotFoundException when status is null")
    void validateAccess_WhenStatusIsNull_ShouldThrowException() {
        assertThrows(AffiliateNotFoundException.class, () -> {
            affiliateService.validateAccess(null, "profile");
        });
    }

    @Test
    @DisplayName("validateAccess: Should throw AffiliateStatusNotAllowedException when status is REJECTED")
    void validateAccess_WhenStatusIsRejected_ShouldThrowException() {
        assertThrows(AffiliateStatusNotAllowedException.class, () -> {
            affiliateService.validateAccess(AffiliateStatus.REJECTED, "profile");
        });

        assertThrows(AffiliateStatusNotAllowedException.class, () -> {
            affiliateService.validateAccess(AffiliateStatus.REJECTED, "metrics");
        });
    }

    @Test
    @DisplayName("validateAccess: Should allow profile access for PENDING status")
    void validateAccess_WhenStatusIsPending_ShouldAllowProfileAccess() {
        assertDoesNotThrow(() -> {
            affiliateService.validateAccess(AffiliateStatus.PENDING, "profile");
        });
    }

    @Test
    @DisplayName("validateAccess: Should allow profile access for APPROVED status")
    void validateAccess_WhenStatusIsApproved_ShouldAllowProfileAccess() {
        assertDoesNotThrow(() -> {
            affiliateService.validateAccess(AffiliateStatus.APPROVED, "profile");
        });
    }

    @Test
    @DisplayName("validateAccess: Should allow profile access for SUSPENDED status")
    void validateAccess_WhenStatusIsSuspended_ShouldAllowProfileAccess() {
        assertDoesNotThrow(() -> {
            affiliateService.validateAccess(AffiliateStatus.SUSPENDED, "profile");
        });
    }

    @Test
    @DisplayName("validateAccess: Should allow metrics access only for APPROVED status")
    void validateAccess_WhenStatusIsNotApproved_ShouldDenyMetricsAccess() {
        assertThrows(AffiliateStatusNotAllowedException.class, () -> {
            affiliateService.validateAccess(AffiliateStatus.PENDING, "metrics");
        });

        assertThrows(AffiliateStatusNotAllowedException.class, () -> {
            affiliateService.validateAccess(AffiliateStatus.SUSPENDED, "metrics");
        });

        assertDoesNotThrow(() -> {
            affiliateService.validateAccess(AffiliateStatus.APPROVED, "metrics");
        });
    }

    @Test
    @DisplayName("validateAccess: Should allow commissions access only for APPROVED status")
    void validateAccess_WhenStatusIsNotApproved_ShouldDenyCommissionsAccess() {
        assertThrows(AffiliateStatusNotAllowedException.class, () -> {
            affiliateService.validateAccess(AffiliateStatus.PENDING, "commissions");
        });

        assertThrows(AffiliateStatusNotAllowedException.class, () -> {
            affiliateService.validateAccess(AffiliateStatus.SUSPENDED, "commissions");
        });

        assertDoesNotThrow(() -> {
            affiliateService.validateAccess(AffiliateStatus.APPROVED, "commissions");
        });
    }

    @Test
    @DisplayName("validateAccess: Should allow coupon access only for APPROVED status")
    void validateAccess_WhenStatusIsNotApproved_ShouldDenyCouponAccess() {
        assertThrows(AffiliateStatusNotAllowedException.class, () -> {
            affiliateService.validateAccess(AffiliateStatus.PENDING, "coupon");
        });

        assertThrows(AffiliateStatusNotAllowedException.class, () -> {
            affiliateService.validateAccess(AffiliateStatus.SUSPENDED, "coupon");
        });

        assertDoesNotThrow(() -> {
            affiliateService.validateAccess(AffiliateStatus.APPROVED, "coupon");
        });
    }

    @Test
    @DisplayName("validateAccess: Should allow support message for all statuses except REJECTED")
    void validateAccess_WhenStatusIsRejected_ShouldDenySupportAccess() {
        assertThrows(AffiliateStatusNotAllowedException.class, () -> {
            affiliateService.validateAccess(AffiliateStatus.REJECTED, "support");
        });

        assertDoesNotThrow(() -> {
            affiliateService.validateAccess(AffiliateStatus.PENDING, "support");
        });

        assertDoesNotThrow(() -> {
            affiliateService.validateAccess(AffiliateStatus.APPROVED, "support");
        });

        assertDoesNotThrow(() -> {
            affiliateService.validateAccess(AffiliateStatus.SUSPENDED, "support");
        });
    }
}