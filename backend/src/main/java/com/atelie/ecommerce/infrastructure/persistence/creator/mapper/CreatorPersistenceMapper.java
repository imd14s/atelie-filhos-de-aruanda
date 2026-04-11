package com.atelie.ecommerce.infrastructure.persistence.creator.mapper;

import com.atelie.ecommerce.domain.creator.model.*;
import com.atelie.ecommerce.infrastructure.persistence.creator.entity.CreatorCommissionEntity;
import com.atelie.ecommerce.infrastructure.persistence.creator.entity.CreatorCouponEntity;
import com.atelie.ecommerce.infrastructure.persistence.creator.entity.CreatorEntity;
import com.atelie.ecommerce.infrastructure.persistence.creator.entity.CreatorSupportMessageEntity;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class CreatorPersistenceMapper {

    public Creator toDomain(CreatorEntity entity) {
        if (entity == null) return null;

        return Creator.builder()
                .id(entity.getId())
                .userId(entity.getUserId())
                .name(entity.getName())
                .email(entity.getEmail())
                .status(toCreatorStatus(entity.getStatus()))
                .code(entity.getCode())
                .commissionRate(entity.getCommissionRate())
                .appliedAt(entity.getAppliedAt())
                .approvedAt(entity.getApprovedAt())
                .rejectedAt(entity.getRejectedAt())
                .suspendedAt(entity.getSuspendedAt())
                .rejectionReason(entity.getRejectionReason())
                .suspensionReason(entity.getSuspensionReason())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public CreatorEntity toEntity(Creator domain) {
        if (domain == null) return null;

        CreatorEntity entity = new CreatorEntity();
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
        entity.setCreatedAt(domain.getCreatedAt());
        entity.setUpdatedAt(domain.getUpdatedAt());

        return entity;
    }

    public CreatorCoupon toDomain(CreatorCouponEntity entity) {
        if (entity == null) return null;

        return CreatorCoupon.builder()
                .id(entity.getId())
                .creatorId(entity.getCreatorId())
                .couponId(entity.getCouponId())
                .discountPercentage(entity.getDiscountPercentage())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public CreatorCouponEntity toEntity(CreatorCoupon domain) {
        if (domain == null) return null;

        CreatorCouponEntity entity = new CreatorCouponEntity();
        entity.setId(domain.getId());
        entity.setCreatorId(domain.getCreatorId());
        entity.setCouponId(domain.getCouponId());
        entity.setDiscountPercentage(domain.getDiscountPercentage());
        entity.setCreatedAt(domain.getCreatedAt());
        entity.setUpdatedAt(domain.getUpdatedAt());

        return entity;
    }

    public CreatorCommission toDomain(CreatorCommissionEntity entity) {
        if (entity == null) return null;

        return CreatorCommission.builder()
                .id(entity.getId())
                .creatorId(entity.getCreatorId())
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

    public CreatorCommissionEntity toEntity(CreatorCommission domain) {
        if (domain == null) return null;

        CreatorCommissionEntity entity = new CreatorCommissionEntity();
        entity.setId(domain.getId());
        entity.setCreatorId(domain.getCreatorId());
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

    public CreatorSupportMessage toDomain(CreatorSupportMessageEntity entity) {
        if (entity == null) return null;

        return CreatorSupportMessage.builder()
                .id(entity.getId())
                .creatorId(entity.getCreatorId())
                .message(entity.getMessage())
                .response(entity.getResponse())
                .status(toSupportMessageStatus(entity.getStatus()))
                .respondedAt(entity.getRespondedAt())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public CreatorSupportMessageEntity toEntity(CreatorSupportMessage domain) {
        if (domain == null) return null;

        CreatorSupportMessageEntity entity = new CreatorSupportMessageEntity();
        entity.setId(domain.getId());
        entity.setCreatorId(domain.getCreatorId());
        entity.setMessage(domain.getMessage());
        entity.setResponse(domain.getResponse());
        entity.setStatus(domain.getStatus() != null ? domain.getStatus().name() : null);
        entity.setRespondedAt(domain.getRespondedAt());
        entity.setCreatedAt(domain.getCreatedAt());
        entity.setUpdatedAt(domain.getUpdatedAt());

        return entity;
    }

    private CreatorStatus toCreatorStatus(String status) {
        if (status == null) return null;
        try {
            return CreatorStatus.valueOf(status.toUpperCase());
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

    private CreatorSupportMessage.SupportMessageStatus toSupportMessageStatus(String status) {
        if (status == null) return null;
        try {
            return CreatorSupportMessage.SupportMessageStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
