package com.atelie.ecommerce.application.service.finance;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.finance.PricingSettingsRequest;
import com.atelie.ecommerce.application.dto.finance.PricingSettingsResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.domain.finance.gateway.PricingSettingsGateway;
import com.atelie.ecommerce.domain.finance.model.PricingSettings;

/**
 * Serviço de gestão das taxas fixas da empresa usadas na precificação.
 *
 * <p>
 * Os percentuais de impostos, taxa de pagamento e perda, o custo do site e a
 * margem padrão são configurados uma única vez e aplicados em todas as fichas
 * de precificação e nas sugestões de preço dos canais de venda.
 * </p>
 */
@Service
@RequiredArgsConstructor
public class PricingSettingsService {

	private static final String AUDIT_RESOURCE_ID = "pricing-settings";

	private final PricingSettingsGateway pricingSettingsGateway;
	private final AuditService auditService;

	/**
	 * Devolve a configuração vigente da empresa.
	 *
	 * <p>
	 * Quando a empresa ainda não ajustou nenhum valor, retorna a configuração
	 * inicial equivalente à tabela de gastos da planilha de controle.
	 * </p>
	 *
	 * @return configuração vigente
	 */
	@Transactional(readOnly = true)
	public PricingSettings currentSettings() {
		return pricingSettingsGateway.findCurrent().orElseGet(PricingSettings::defaults);
	}

	/**
	 * Lê a configuração vigente para exibição no painel.
	 *
	 * @return configuração vigente
	 */
	@Transactional(readOnly = true)
	public PricingSettingsResponse get() {
		return PricingSettingsResponse.from(currentSettings());
	}

	/**
	 * Atualiza as taxas fixas da empresa.
	 *
	 * @param request   novos valores das taxas
	 * @param principal usuário autenticado
	 * @return configuração atualizada
	 */
	@Transactional
	public PricingSettingsResponse update(PricingSettingsRequest request, UserPrincipal principal) {
		PricingSettings existing = currentSettings();
		PricingSettings updated = pricingSettingsGateway.save(new PricingSettings(existing.id(),
				request.defaultMarginPercent(), request.taxPercent(), request.siteCost(),
				request.paymentFeePercent(), request.lossPercent(), existing.createdAt(), null));
		auditService.log(AuditAction.UPDATE, AuditResource.FINANCE, AUDIT_RESOURCE_ID,
				"Taxas de precificação atualizadas: margem " + updated.defaultMarginPercent() + ", impostos "
						+ updated.taxPercent() + ", custo do site " + updated.siteCost(),
				principal);
		return PricingSettingsResponse.from(updated);
	}
}
