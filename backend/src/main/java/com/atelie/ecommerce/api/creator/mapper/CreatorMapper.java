package com.atelie.ecommerce.api.creator.mapper;

import com.atelie.ecommerce.application.dto.creator.CreatorDTO;
import com.atelie.ecommerce.application.dto.creator.CreatorRequest;
import com.atelie.ecommerce.application.dto.creator.CreatorCouponDTO;
import com.atelie.ecommerce.domain.creator.model.Creator;
import com.atelie.ecommerce.domain.creator.model.CreatorStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Mapper para conversão entre Creator e DTOs.
 * Responsável por traduzir entre camadas de domínio e API.
 */
@Component
public class CreatorMapper {

    /**
     * Converte Request DTO para entidade de domínio.
     * @param request DTO de solicitação
     * @return entidade Creator
     */
    public Creator toEntity(CreatorRequest request) {
        if (request == null) return null;
        
        return Creator.builder()
                .userId(request.userId())
                .name(request.name())
                .email(request.email())
                .status(CreatorStatus.PENDING)
                .appliedAt(java.time.LocalDateTime.now())
                .build();
    }

    /**
     * Converte entidade de domínio para Response DTO.
     * @param creator entidade do domínio
     * @return DTO de resposta
     */
    public CreatorDTO toDTO(Creator creator) {
        if (creator == null) return null;
        
        return new CreatorDTO(
            creator.getId(),
            creator.getUserId(),
            creator.getName(),
            creator.getEmail(),
            creator.getCode(),
            creator.getCommissionRate(),
            creator.getStatus() != null ? creator.getStatus().name() : null,
            creator.getCreatedAt(),
            creator.getUpdatedAt(),
            creator.getApprovedAt(),
            creator.getSuspendedAt()
        );
    }

    /**
     * Converte status string para enum CreatorStatus.
     * @param status status em string
     * @return enum CreatorStatus
     */
    public CreatorStatus toStatus(String status) {
        if (status == null) return null;
        try {
            return CreatorStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
    /**
     * Converte CreatorCoupon e detalhes do Cupom de Marketing para DTO.
     * @param creatorCoupon vínculo do criador
     * @param coupon detalhes do cupom no marketing
     * @return DTO enriquecido
     */
    public CreatorCouponDTO toCreatorCouponDTO(com.atelie.ecommerce.domain.creator.model.CreatorCoupon creatorCoupon, com.atelie.ecommerce.domain.marketing.model.Coupon coupon) {
        if (creatorCoupon == null || coupon == null) return null;
        
        return new CreatorCouponDTO(
            creatorCoupon.getId(),
            creatorCoupon.getCreatorId(),
            coupon.getCode(),
            creatorCoupon.getDiscountPercentage(),
            coupon.getActive(),
            coupon.getUsedCount(),
            coupon.getUsageLimit()
        );
    }
}
