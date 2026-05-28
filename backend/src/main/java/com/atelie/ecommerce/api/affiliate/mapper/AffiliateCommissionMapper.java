package com.atelie.ecommerce.api.affiliate.mapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateCommissionDTO;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateCommissionStatementDTO;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateCommissionSummaryDTO;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission;
import com.atelie.ecommerce.domain.affiliate.model.CommissionStatus;

/**
 * Mapper para conversão entre AffiliateCommission entity DTOs. Responsável por
 * traduzir entre camadas de domínio entity API.
 */
@Component
public class AffiliateCommissionMapper {

	/**
	 * Converte entidade de domínio para Response DTO.
	 *
	 * @param commission
	 *            entidade de comissão
	 * @return DTO de comissão
	 */
	public AffiliateCommissionDTO toDTO(AffiliateCommission commission) {
		if (commission == null)
			return null;

		return new AffiliateCommissionDTO(commission.getId(), commission.getAffiliateId(), commission.getOrderId(),
				commission.getValue(), commission.getStatus() != null ? commission.getStatus().name() : null,
				commission.getCreatedAt(), commission.getAvailableAt(), commission.getPaidAt());
	}

	/**
	 * Converte lista de entidades para lista de DTOs.
	 *
	 * @param commissions
	 *            lista de entidades
	 * @return lista de DTOs
	 */
	public List<AffiliateCommissionDTO> toDTOList(List<AffiliateCommission> commissions) {
		if (commissions == null)
			return List.of();

		return commissions.stream().map(this::toDTO).collect(Collectors.toList());
	}

	/**
	 * Converte lista de entidades para um Statement completo (Lista + Resumo).
	 *
	 * @param commissions
	 *            lista de entidades
	 * @return DTO de extrato completo
	 */
	public AffiliateCommissionStatementDTO toStatementDTO(List<AffiliateCommission> commissions) {
		List<AffiliateCommissionDTO> dtoList = toDTOList(commissions);
		AffiliateCommissionSummaryDTO summary = toSummaryDTO(commissions);

		return new AffiliateCommissionStatementDTO(dtoList, summary);
	}

	/**
	 * Calcula o resumo das comissões.
	 *
	 * @param commissions
	 *            lista de entidades
	 * @return DTO de resumo
	 */
	private AffiliateCommissionSummaryDTO toSummaryDTO(List<AffiliateCommission> commissions) {
		if (commissions == null || commissions.isEmpty()) {
			return new AffiliateCommissionSummaryDTO(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
					0, 0);
		}

		BigDecimal totalPending = BigDecimal.ZERO;
		BigDecimal totalAvailable = BigDecimal.ZERO;
		BigDecimal totalPaid = BigDecimal.ZERO;
		BigDecimal totalCancelled = BigDecimal.ZERO;
		int pendingCount = 0;
		int availableCount = 0;

for (AffiliateCommission commission : commissions) {
      BigDecimal commissionValue = commission.getValue() != null ? commission.getValue() : BigDecimal.ZERO;
if (commission.getStatus() == CommissionStatus.PENDING) {
        totalPending = totalPending.add(commissionValue);
        pendingCount++;
      } else if (commission.getStatus() == CommissionStatus.AVAILABLE) {
        totalAvailable = totalAvailable.add(commissionValue);
        availableCount++;
      } else if (commission.getStatus() == CommissionStatus.PAID) {
        totalPaid = totalPaid.add(commissionValue);
      } else if (commission.getStatus() == CommissionStatus.CANCELLED) {
        totalCancelled = totalCancelled.add(commissionValue);
      }
		}

		return new AffiliateCommissionSummaryDTO(totalPending, totalAvailable, totalPaid, totalCancelled, pendingCount,
				availableCount);
	}

	/**
	 * Converte status string para enum CommissionStatus.
	 *
	 * @param status
	 *            status em string
	 * @return enum CommissionStatus
	 */
	public CommissionStatus toStatus(String status) {
		if (status == null)
			return null;
		try {
			return CommissionStatus.valueOf(status.toUpperCase());
		} catch (IllegalArgumentException entity) {
			return null;
		}
	}
}
