package com.atelie.ecommerce.api.creator.mapper;

import com.atelie.ecommerce.application.dto.creator.CreatorCommissionDTO;
import com.atelie.ecommerce.domain.creator.model.CreatorCommission;
import com.atelie.ecommerce.domain.creator.model.CommissionStatus;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Mapper para conversão entre CreatorCommission e DTOs.
 * Responsável por traduzir entre camadas de domínio e API.
 */
@Component
public class CreatorCommissionMapper {

    /**
     * Converte entidade de domínio para Response DTO.
     * @param commission entidade de comissão
     * @return DTO de comissão
     */
    public CreatorCommissionDTO toDTO(CreatorCommission commission) {
        if (commission == null) return null;
        
        return new CreatorCommissionDTO(
            commission.getId(),
            commission.getCreatorId(),
            commission.getOrderId(),
            commission.getValue(),
            commission.getStatus() != null ? commission.getStatus().name() : null,
            commission.getCreatedAt(),
            commission.getAvailableAt(),
            commission.getPaidAt()
        );
    }

    /**
     * Converte lista de entidades para lista de DTOs.
     * @param commissions lista de entidades
     * @return lista de DTOs
     */
    public List<CreatorCommissionDTO> toDTOList(List<CreatorCommission> commissions) {
        if (commissions == null) return List.of();
        
        return commissions.stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Converte status string para enum CommissionStatus.
     * @param status status em string
     * @return enum CommissionStatus
     */
    public CommissionStatus toStatus(String status) {
        if (status == null) return null;
        try {
            return CommissionStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
