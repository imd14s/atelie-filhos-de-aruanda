package com.atelie.ecommerce.api.affiliate.mapper;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateDTO;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateRequest;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateCouponDTO;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Mapper para conversão entre Affiliate e DTOs.
 * Responsável por traduzir entre camadas de domínio e API.
 */
@Component
public class AffiliateMapper {

    /**
     * Converte Request DTO para entidade de domínio.
     * @param request DTO de solicitação
     * @return entidade Affiliate
     */
    public Affiliate toEntity(AffiliateRequest request) {
        if (request == null) return null;
        
        return Affiliate.builder()
                .userId(request.userId())
                .name(request.name())
                .email(request.email())
                .status(AffiliateStatus.PENDING)
                .appliedAt(java.time.LocalDateTime.now())
                .build();
    }

    /**
     * Converte entidade de domínio para Response DTO sem documento.
     * @param affiliate entidade do domínio
     * @return DTO de resposta
     */
    public AffiliateDTO toDTO(Affiliate affiliate) {
        return toDTO(affiliate, null);
    }

    /**
     * Converte entidade de domínio para Response DTO.
     * @param affiliate entidade do domínio
     * @param document CPF/CNPJ do criador (vem do User)
     * @return DTO de resposta
     */
    public AffiliateDTO toDTO(Affiliate affiliate, String document) {
        if (affiliate == null) return null;
        
        return new AffiliateDTO(
            affiliate.getId(),
            affiliate.getUserId(),
            affiliate.getName(),
            affiliate.getEmail(),
            document,
            affiliate.getCode(),
            affiliate.getCommissionRate(),
            affiliate.getStatus() != null ? affiliate.getStatus().name() : null,
            affiliate.getBankCode(),
            affiliate.getBankAgency(),
            affiliate.getBankAccount(),
            affiliate.getBankAccountType(),
            affiliate.getPixKey(),
            affiliate.getAppliedAt(),
            affiliate.getApprovedAt(),
            affiliate.getRejectedAt(),
            affiliate.getSuspendedAt(),
            affiliate.getRejectionReason(),
            affiliate.getSuspensionReason(),
            affiliate.getCreatedAt(),
            affiliate.getUpdatedAt()
        );
    }

    /**
     * Converte status string para enum AffiliateStatus.
     * @param status status em string
     * @return enum AffiliateStatus
     */
    public AffiliateStatus toStatus(String status) {
        if (status == null) return null;
        try {
            return AffiliateStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
    /**
     * Converte AffiliateCoupon e detalhes do Cupom de Marketing para DTO.
     * @param affiliateCoupon vínculo do criador
     * @param coupon detalhes do cupom no marketing
     * @return DTO enriquecido
     */
    public AffiliateCouponDTO toAffiliateCouponDTO(com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon affiliateCoupon, com.atelie.ecommerce.domain.marketing.model.Coupon coupon) {
        if (affiliateCoupon == null || coupon == null) return null;
        
        return new AffiliateCouponDTO(
            affiliateCoupon.getId(),
            affiliateCoupon.getAffiliateId(),
            coupon.getCode(),
            affiliateCoupon.getDiscountPercentage(),
            coupon.getActive(),
            coupon.getUsedCount(),
            coupon.getUsageLimit()
        );
    }
}
