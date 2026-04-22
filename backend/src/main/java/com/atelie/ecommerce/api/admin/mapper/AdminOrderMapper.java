package com.atelie.ecommerce.api.admin.mapper;

import org.springframework.stereotype.Component;
import com.atelie.ecommerce.application.dto.admin.AdminOrderSummaryResponse;
import com.atelie.ecommerce.domain.order.model.Order;

/**
 * Mapper para conversão entre o modelo de domínio Order entity DTOs administrativos.
 */
@Component
public class AdminOrderMapper {

    /**
     * Converte o modelo de domínio Order para o DTO de resumo administrativo.
     */
    public AdminOrderSummaryResponse toSummaryResponse(Order domain) {
        if (domain == null) return null;
        
        return new AdminOrderSummaryResponse(
                domain.getId(),
                domain.getCustomerName(),
                domain.getCustomerEmail(),
                domain.getStatus(),
                domain.getTotalAmount(),
                domain.getFinalTotal(),
                domain.getCreatedAt(),
                domain.getPaymentMethod(),
                domain.getShippingProvider(),
                domain.getTrackingCode()
        );
    }
}
