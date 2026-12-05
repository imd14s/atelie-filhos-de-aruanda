package com.atelie.ecommerce.application.service.finance;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.finance.SalesChannelFeeRequest;
import com.atelie.ecommerce.application.dto.finance.SalesChannelRequest;
import com.atelie.ecommerce.application.dto.finance.SalesChannelResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.exception.InvalidPricingException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.finance.gateway.SalesChannelGateway;
import com.atelie.ecommerce.domain.finance.model.SalesChannel;
import com.atelie.ecommerce.domain.finance.model.SalesChannelFee;
import com.atelie.ecommerce.domain.finance.model.SalesChannelFeeType;

/**
 * Serviço de gestão dos canais de venda e das taxas praticadas em cada um.
 */
@Service
@RequiredArgsConstructor
public class SalesChannelService {

	private final SalesChannelGateway salesChannelGateway;
	private final AuditService auditService;

	/**
	 * Lista todos os canais de venda cadastrados.
	 *
	 * @return lista de canais com o total de suas taxas
	 */
	@Transactional(readOnly = true)
	public List<SalesChannelResponse> listAll() {
		return salesChannelGateway.findAllOrderByName().stream().map(SalesChannelResponse::from).toList();
	}

	/**
	 * Lista os canais ativos para o cálculo das sugestões de preço.
	 *
	 * @return lista de canais ativos com suas taxas
	 */
	@Transactional(readOnly = true)
	public List<SalesChannel> listActiveChannels() {
		return salesChannelGateway.findAllActive();
	}

	/**
	 * Cadastra um novo canal de venda com suas taxas.
	 *
	 * @param request   dados do canal e das taxas
	 * @param principal usuário autenticado
	 * @return canal criado
	 */
	@Transactional
	public SalesChannelResponse create(SalesChannelRequest request, UserPrincipal principal) {
		String normalizedName = request.name().trim();
		salesChannelGateway.findByNameIgnoreCase(normalizedName).ifPresent(existing -> {
			throw new ConflictException("Já existe um canal de venda cadastrado com esse nome.");
		});
		boolean active = request.active() == null || request.active();
		SalesChannel saved = salesChannelGateway.save(new SalesChannel(null, normalizedName, active,
				normalizeNotes(request.notes()), buildFees(request.fees()), null, null));
		auditService.log(AuditAction.CREATE, AuditResource.FINANCE, saved.id().toString(),
				"Canal de venda cadastrado: " + saved.name(), principal);
		return SalesChannelResponse.from(saved);
	}

	/**
	 * Atualiza um canal de venda e substitui a lista de suas taxas.
	 *
	 * @param channelId identificador do canal
	 * @param request   novos dados do canal e das taxas
	 * @param principal usuário autenticado
	 * @return canal atualizado
	 */
	@Transactional
	public SalesChannelResponse update(UUID channelId, SalesChannelRequest request, UserPrincipal principal) {
		SalesChannel existing = salesChannelGateway.findById(channelId)
				.orElseThrow(() -> new NotFoundException("Canal de venda não encontrado."));
		String normalizedName = request.name().trim();
		salesChannelGateway.findByNameIgnoreCase(normalizedName).ifPresent(other -> {
			if (!other.id().equals(channelId)) {
				throw new ConflictException("Já existe outro canal de venda cadastrado com esse nome.");
			}
		});
		boolean active = request.active() == null ? existing.active() : request.active();
		SalesChannel updated = salesChannelGateway.save(new SalesChannel(channelId, normalizedName, active,
				normalizeNotes(request.notes()), buildFees(request.fees()), existing.createdAt(), null));
		auditService.log(AuditAction.UPDATE, AuditResource.FINANCE, updated.id().toString(),
				"Canal de venda atualizado: " + updated.name(), principal);
		return SalesChannelResponse.from(updated);
	}

	/**
	 * Exclui um canal de venda e suas taxas.
	 *
	 * @param channelId identificador do canal
	 * @param principal usuário autenticado
	 */
	@Transactional
	public void delete(UUID channelId, UserPrincipal principal) {
		SalesChannel existing = salesChannelGateway.findById(channelId)
				.orElseThrow(() -> new NotFoundException("Canal de venda não encontrado."));
		salesChannelGateway.deleteById(channelId);
		auditService.log(AuditAction.DELETE, AuditResource.FINANCE, channelId.toString(),
				"Canal de venda excluído: " + existing.name(), principal);
	}

	/**
	 * Converte as taxas informadas em modelos de domínio validando cada tipo.
	 *
	 * @param feeRequests taxas informadas na requisição
	 * @return lista de taxas pronta para persistir
	 */
	private List<SalesChannelFee> buildFees(List<SalesChannelFeeRequest> feeRequests) {
		List<SalesChannelFee> fees = new ArrayList<>();
		if (feeRequests == null) {
			return fees;
		}
		for (SalesChannelFeeRequest feeRequest : feeRequests) {
			if (feeRequest.feeType() == SalesChannelFeeType.PERCENT) {
				BigDecimal percent = requirePercent(feeRequest);
				fees.add(new SalesChannelFee(null, feeRequest.description().trim(), SalesChannelFeeType.PERCENT,
						percent, null));
			} else {
				BigDecimal amount = requireAmount(feeRequest);
				fees.add(new SalesChannelFee(null, feeRequest.description().trim(), SalesChannelFeeType.FIXED, null,
						amount));
			}
		}
		return fees;
	}

	/**
	 * Exige o percentual de uma taxa percentual.
	 *
	 * @param feeRequest taxa informada
	 * @return percentual validado
	 */
	private BigDecimal requirePercent(SalesChannelFeeRequest feeRequest) {
		if (feeRequest.percent() == null) {
			throw new InvalidPricingException(
					"Informe o percentual da taxa \"" + feeRequest.description().trim() + "\".");
		}
		return feeRequest.percent();
	}

	/**
	 * Exige o valor de uma taxa fixa.
	 *
	 * @param feeRequest taxa informada
	 * @return valor validado
	 */
	private BigDecimal requireAmount(SalesChannelFeeRequest feeRequest) {
		if (feeRequest.amount() == null) {
			throw new InvalidPricingException(
					"Informe o valor da taxa \"" + feeRequest.description().trim() + "\".");
		}
		return feeRequest.amount();
	}

	/**
	 * Normaliza observações vazias para nulo.
	 *
	 * @param notes observação informada
	 * @return observação pronta para persistir
	 */
	private String normalizeNotes(String notes) {
		if (notes == null || notes.trim().isEmpty()) {
			return null;
		}
		return notes.trim();
	}
}
