package com.atelie.ecommerce.infrastructure.persistence.affiliate.mapper;

import com.atelie.ecommerce.domain.affiliate.model.*;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateCommissionEntity;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateCouponEntity;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateEntity;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateSupportMessageEntity;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class AffiliatePersistenceMapper {

    public Affiliate toDomain(AffiliateEntity entity) {
        if (entity == null) return null;

        return Affiliate.builder()
                .id(entity.getId())
                .userId(entity.getUserId())
                .name(entity.getName())
                .email(entity.getEmail())
                .status(toAffiliateStatus(entity.getStatus()))
                .code(entity.getCode())
                .commissionRate(entity.getCommissionRate())
                .appliedAt(entity.getAppliedAt())
                .approvedAt(entity.getApprovedAt())
                .rejectedAt(entity.getRejectedAt())
                .suspendedAt(entity.getSuspendedAt())
                .rejectionReason(entity.getRejectionReason())
                .suspensionReason(entity.getSuspensionReason())
                .bankCode(entity.getBankCode())
                .bankAgency(entity.getBankAgency())
                .bankAccount(entity.getBankAccount())
                .bankAccountType(entity.getBankAccountType())
                .pixKey(entity.getPixKey())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public AffiliateEntity toEntity(Affiliate domain) {
        if (domain == null) return null;

        AffiliateEntity entity = new AffiliateEntity();
        entity.setId(domain.getId());
        entity.setUserId(domain.getUserId());
        entity.setName(domain.getName());
        entity.setEmail(domain.getEmail());
        entity.setStatus(domain.getStatus() != null ? domain.getStatus().name() : null);
        entity.setCode(domain.getCode());
        entity.setCommissionRate(domain.getCommissionRate());
        entity.setAppliedAt(domain.getAppliedAt());
        entity.setApprovedAt(domain.getApprovedAt());
        entity.setRejectedAt(domain.getRejectedAt());
        entity.setSuspendedAt(domain.getSuspendedAt());
        entity.setRejectionReason(domain.getRejectionReason());
        entity.setSuspensionReason(domain.getSuspensionReason());
        entity.setBankCode(domain.getBankCode());
        entity.setBankAgency(domain.getBankAgency());
        entity.setBankAccount(domain.getBankAccount());
        entity.setBankAccountType(domain.getBankAccountType());
        entity.setPixKey(domain.getPixKey());
        entity.setCreatedAt(domain.getCreatedAt());
        entity.setUpdatedAt(domain.getUpdatedAt());

        return entity;
    }

    public AffiliateCoupon toDomain(AffiliateCouponEntity entity) {
        if (entity == null) return null;

        return AffiliateCoupon.builder()
                .id(entity.getId())
                .affiliateId(entity.getAffiliateId())
                .couponId(entity.getCouponId())
                .discountPercentage(entity.getDiscountPercentage())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public AffiliateCouponEntity toEntity(AffiliateCoupon domain) {
        if (domain == null) return null;

        AffiliateCouponEntity entity = new AffiliateCouponEntity();
        entity.setId(domain.getId());
        entity.setAffiliateId(domain.getAffiliateId());
        entity.setCouponId(domain.getCouponId());
        entity.setDiscountPercentage(domain.getDiscountPercentage());
        entity.setCreatedAt(domain.getCreatedAt());
        entity.setUpdatedAt(domain.getUpdatedAt());

        return entity;
    }

    public AffiliateCommission toDomain(AffiliateCommissionEntity entity) {
        if (entity == null) return null;

        return AffiliateCommission.builder()
                .id(entity.getId())
                .affiliateId(entity.getAffiliateId())
                .orderId(entity.getOrderId())
                .value(entity.getValue())
                .status(toCommissionStatus(entity.getStatus()))
                .availableAt(entity.getAvailableAt())
                .paidAt(entity.getPaidAt())
                .cancelledAt(entity.getCancelledAt())
                .cancellationReason(entity.getCancellationReason())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public AffiliateCommissionEntity toEntity(AffiliateCommission domain) {
        if (domain == null) return null;

        AffiliateCommissionEntity entity = new AffiliateCommissionEntity();
        entity.setId(domain.getId());
        entity.setAffiliateId(domain.getAffiliateId());
        entity.setOrderId(domain.getOrderId());
        entity.setValue(domain.getValue());
        entity.setStatus(domain.getStatus() != null ? domain.getStatus().name() : null);
        entity.setAvailableAt(domain.getAvailableAt());
        entity.setPaidAt(domain.getPaidAt());
        entity.setCancelledAt(domain.getCancelledAt());
        entity.setCancellationReason(domain.getCancellationReason());
        entity.setCreatedAt(domain.getCreatedAt());
        entity.setUpdatedAt(domain.getUpdatedAt());

        return entity;
    }

    public AffiliateSupportMessage toDomain(AffiliateSupportMessageEntity entity) {
        if (entity == null) return null;

        return AffiliateSupportMessage.builder()
                .id(entity.getId())
                .affiliateId(entity.getAffiliateId())
                .message(entity.getMessage())
                .response(entity.getResponse())
                .status(toSupportMessageStatus(entity.getStatus()))
                .respondedAt(entity.getRespondedAt())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public AffiliateSupportMessageEntity toEntity(AffiliateSupportMessage domain) {
        if (domain == null) return null;

        AffiliateSupportMessageEntity entity = new AffiliateSupportMessageEntity();
        entity.setId(domain.getId());
        entity.setAffiliateId(domain.getAffiliateId());
        entity.setMessage(domain.getMessage());
        entity.setResponse(domain.getResponse());
        entity.setStatus(domain.getStatus() != null ? domain.getStatus().name() : null);
        entity.setRespondedAt(domain.getRespondedAt());
        entity.setCreatedAt(domain.getCreatedAt());
        entity.setUpdatedAt(domain.getUpdatedAt());

        return entity;
    }

    private AffiliateStatus toAffiliateStatus(String status) {
        if (status == null) return null;
        try {
            return AffiliateStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private CommissionStatus toCommissionStatus(String status) {
        if (status == null) return null;
        try {
            return CommissionStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private AffiliateSupportMessage.SupportMessageStatus toSupportMessageStatus(String status) {
        if (status == null) return null;
        try {
            return AffiliateSupportMessage.SupportMessageStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
