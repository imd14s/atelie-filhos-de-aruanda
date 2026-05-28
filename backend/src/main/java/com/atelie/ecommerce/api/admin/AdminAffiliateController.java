package com.atelie.ecommerce.api.admin;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.affiliate.mapper.AffiliateCommissionMapper;
import com.atelie.ecommerce.api.affiliate.mapper.AffiliateMapper;
import com.atelie.ecommerce.application.dto.affiliate.*;
import com.atelie.ecommerce.application.service.affiliate.AffiliateCommissionService;
import com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService;
import com.atelie.ecommerce.application.service.affiliate.AffiliateMetricsService;
import com.atelie.ecommerce.application.service.affiliate.AffiliateService;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Controller administrativo para gestão do Affiliate Program. Acesso restrito a
 * usuários com role ADMIN.
 */
@RestController
@RequestMapping("/api/admin/affiliates")
@RequiredArgsConstructor
@Tag(name = "Admin Affiliate", description = "Endpoints administrativos para gestão de criadores")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAffiliateController {

private final AffiliateService affiliateService;
private final AffiliateCouponService affiliateCouponService;
private final AffiliateCommissionService commissionService;
private final AffiliateMetricsService metricsService;
private final AffiliateMapper affiliateMapper;
private final AffiliateCommissionMapper commissionMapper;

	/**
	 * Lista todos os criadores cadastrados com suporte a paginação e filtro por status.
	 *
	 * @param status   Filtro opcional por status (PENDING, APPROVED, etc).
	 * @param pageable Configurações de paginação.
	 * @return ResponseEntity contendo uma página de {@link AffiliateDTO}.
	 */
	@GetMapping
	@Operation(summary = "Listar todos os criadores com paginação entity filtro de status")
	public ResponseEntity<Page<AffiliateDTO>> getAll(@RequestParam(required = false) String status, Pageable pageable) {
		Page<Affiliate> affiliates = affiliateService.findAll(status, pageable);
		return ResponseEntity
				.ok(affiliates.map(affiliate -> affiliateMapper.toDTO(affiliate, affiliateService.getDocumentByUserId(affiliate.getUserId()),
						affiliateService.getCellphoneByUserId(affiliate.getUserId()))));
	}

	/**
	 * Recupera os detalhes completos de um criador específico pelo seu UUID.
	 *
	 * @param affiliateId O UUID do criador.
	 * @return ResponseEntity contendo o {@link AffiliateDTO}.
	 */
	@GetMapping("/{id}")
	@Operation(summary = "Buscar criador por ID")
	public ResponseEntity<AffiliateDTO> getById(@PathVariable("id") UUID affiliateId) {
		Affiliate affiliate = affiliateService.findById(affiliateId);
		String document = affiliateService.getDocumentByUserId(affiliate.getUserId());
		String cellphone = affiliateService.getCellphoneByUserId(affiliate.getUserId());
		return ResponseEntity.ok(affiliateMapper.toDTO(affiliate, document, cellphone));
	}

	/**
	 * Aprova uma solicitação de criador, definindo sua taxa de comissão e gerando cupom.
	 *
	 * @param affiliateId O UUID do criador a ser aprovado.
	 * @param request     DTO contendo a taxa de comissão e configurações do cupom.
	 * @return ResponseEntity contendo os dados do criador aprovado.
	 */
@PostMapping("/{id}/approve")
@Operation(summary = "Aprovar solicitação de criador entity configurar taxas/cupom")
@Transactional
public ResponseEntity<AffiliateDTO> approve(@PathVariable("id") UUID affiliateId,
@RequestBody @Valid AffiliateApprovalRequest request) {

// 1. Aprovar o criador no domínio entity definir taxa de comissão
Affiliate affiliate = affiliateService.approve(affiliateId, request.commissionRate());

// 2. Criar cupom do criador se ainda não existir (código = código do criador)
affiliateCouponService.findByAffiliateIdOptional(affiliateId).orElseGet(() -> {
String code = affiliate.getCode();
java.math.BigDecimal discount = request.couponDiscountPercentage() != null
? request.couponDiscountPercentage()
: java.math.BigDecimal.valueOf(5.00);
return affiliateCouponService.createAffiliateCoupon(affiliateId, code, discount);
});

String document = affiliateService.getDocumentByUserId(affiliate.getUserId());
String cellphone = affiliateService.getCellphoneByUserId(affiliate.getUserId());
return ResponseEntity.ok(affiliateMapper.toDTO(affiliate, document, cellphone));
}

	/**
	 * Rejeita uma solicitação de adesão ao programa.
	 *
	 * @param affiliateId O UUID do criador.
	 * @param body        Mapa contendo o motivo da rejeição ("reason").
	 * @return ResponseEntity contendo os dados do criador com status REJECTED.
	 */
	@PostMapping("/{id}/reject")
	@Operation(summary = "Rejeitar solicitação de criador")
	public ResponseEntity<AffiliateDTO> reject(@PathVariable("id") UUID affiliateId, @RequestBody Map<String, String> body) {
		String reason = body.get("reason");
		Affiliate affiliate = affiliateService.reject(affiliateId, reason);
		String document = affiliateService.getDocumentByUserId(affiliate.getUserId());
		String cellphone = affiliateService.getCellphoneByUserId(affiliate.getUserId());
		return ResponseEntity.ok(affiliateMapper.toDTO(affiliate, document, cellphone));
	}

	/**
	 * Suspende temporariamente as operações de um criador ativo.
	 *
	 * @param affiliateId O UUID do criador.
	 * @param body        Mapa contendo o motivo da suspensão ("reason").
	 * @return ResponseEntity contendo os dados do criador com status SUSPENDED.
	 */
	@PostMapping("/{id}/suspend")
	@Operation(summary = "Suspender um criador ativo")
	public ResponseEntity<AffiliateDTO> suspend(@PathVariable("id") UUID affiliateId, @RequestBody Map<String, String> body) {
		String reason = body.get("reason");
		Affiliate affiliate = affiliateService.suspend(affiliateId, reason);
		String document = affiliateService.getDocumentByUserId(affiliate.getUserId());
		String cellphone = affiliateService.getCellphoneByUserId(affiliate.getUserId());
		return ResponseEntity.ok(affiliateMapper.toDTO(affiliate, document, cellphone));
	}

	/**
	 * Reativa um criador que estava previamente suspenso.
	 *
	 * @param affiliateId O UUID do criador.
	 * @return ResponseEntity contendo os dados do criador com status APPROVED.
	 */
	@PostMapping("/{id}/reinstate")
	@Operation(summary = "Reativar um criador suspenso")
	public ResponseEntity<AffiliateDTO> reinstate(@PathVariable("id") UUID affiliateId) {
		Affiliate affiliate = affiliateService.reinstate(affiliateId);
		String document = affiliateService.getDocumentByUserId(affiliate.getUserId());
		String cellphone = affiliateService.getCellphoneByUserId(affiliate.getUserId());
		return ResponseEntity.ok(affiliateMapper.toDTO(affiliate, document, cellphone));
	}

	/**
	 * Cria simultaneamente um novo usuário e um perfil de criador já aprovado.
	 *
	 * @param request DTO com dados do usuário e configurações de afiliado.
	 * @return ResponseEntity contendo o {@link AffiliateDTO} do criador criado.
	 */
	@PostMapping
	@Operation(summary = "Criar novo usuário entity criador aprovado simultaneamente")
	public ResponseEntity<AffiliateDTO> create(@RequestBody @Valid AffiliateCreateRequest request) {
		Affiliate affiliate = affiliateService.createFullAffiliate(request);
		String document = request.document();
		String cellphone = affiliateService.getCellphoneByUserId(affiliate.getUserId());
		return ResponseEntity.status(HttpStatus.CREATED).body(affiliateMapper.toDTO(affiliate, document, cellphone));
	}

	/**
	 * Atualiza dados cadastrais e configurações de um criador existente.
	 *
	 * @param affiliateId O UUID do criador.
	 * @param request     DTO com os novos dados.
	 * @return ResponseEntity contendo o criador atualizado.
	 */
	@PatchMapping("/{id}")
	@Operation(summary = "Atualização completa de dados do criador entity usuário")
	public ResponseEntity<AffiliateDTO> update(@PathVariable("id") UUID affiliateId,
			@RequestBody @Valid AffiliateUpdateRequest request) {
		Affiliate affiliate = affiliateService.update(affiliateId, request);
		String document = affiliateService.getDocumentByUserId(affiliate.getUserId());
		String cellphone = affiliateService.getCellphoneByUserId(affiliate.getUserId());
		return ResponseEntity.ok(affiliateMapper.toDTO(affiliate, document, cellphone));
	}

	/**
	 * Atualiza apenas a taxa de comissão de um criador específico.
	 *
	 * @param affiliateId O UUID do criador.
	 * @param body        Mapa contendo a nova "commissionRate".
	 * @return ResponseEntity sem conteúdo (204).
	 */
	@PatchMapping("/{id}/commission")
	@Operation(summary = "Atualizar taxa de comissão de um criador")
	public ResponseEntity<Void> updateCommission(@PathVariable("id") UUID affiliateId,
			@RequestBody Map<String, java.math.BigDecimal> body) {
		java.math.BigDecimal rate = body.get("commissionRate");
		affiliateService.updateCommissionRate(affiliateId, rate);
		return ResponseEntity.noContent().build();
	}

	/**
	 * Atualiza a porcentagem de desconto vinculada ao cupom de um criador.
	 *
	 * @param affiliateId O UUID do criador.
	 * @param body        Mapa contendo a nova "discountPercentage".
	 * @return ResponseEntity contendo os detalhes atualizados do cupom.
	 */
@PatchMapping("/{id}/coupon")
@Operation(summary = "Atualizar porcentagem de desconto do cupom do criador")
public ResponseEntity<AffiliateCouponDTO> updateCoupon(@PathVariable("id") UUID affiliateId,
@RequestBody Map<String, java.math.BigDecimal> body) {
java.math.BigDecimal discount = body.get("discountPercentage");
com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon affiliateCoupon = affiliateCouponService
.updateDiscountPercentage(affiliateId, discount);

return ResponseEntity.ok(affiliateMapper.toAffiliateCouponDTO(affiliateCoupon));
}

    /**
     * Recupera o histórico de comissões de um criador específico para fins administrativos.
     *
     * @param affiliateId O UUID do criador.
     * @return ResponseEntity contendo o extrato consolidado.
     */
    @GetMapping("/{id}/commissions")
    @Operation(summary = "Listar extrato de comissões de um criador")
    public ResponseEntity<AffiliateCommissionStatementDTO> getCommissions(@PathVariable("id") UUID affiliateId) {
        // Garantir que o criador exista (Dispara 404 se não encontrado)
        affiliateService.findById(affiliateId);

        List<com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission> commissions = commissionService
            .findByAffiliateId(affiliateId);
        return ResponseEntity.ok(commissionMapper.toStatementDTO(commissions));
    }

    /**
     * Pays a single available commission for a specific affiliate.
     * Transitions the commission from AVAILABLE to PAID.
     *
     * @param affiliateId The UUID of the affiliate.
     * @param commissionId The UUID of the commission to pay.
     * @return ResponseEntity containing the payment result.
     */
    @PostMapping("/{id}/commissions/{commissionId}/pay")
    @Operation(summary = "Pagar uma comissão individual de um criador")
    @Transactional
    public ResponseEntity<AffiliateCommissionPayResultDTO> payCommission(
        @PathVariable("id") UUID affiliateId,
        @PathVariable("commissionId") UUID commissionId) {
        // Garantir que o criador exista (Dispara 404 se não encontrado)
        affiliateService.findById(affiliateId);

        com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission commission = commissionService
            .payCommission(commissionId);

        // Validate commission belongs to the affiliate
        if (!commission.getAffiliateId().equals(affiliateId)) {
            throw new org.springframework.security.access.AccessDeniedException(
                "Commission does not belong to this affiliate");
        }

        AffiliateCommissionPayResultDTO result = new AffiliateCommissionPayResultDTO(
            commission.getId(), commission.getAffiliateId(), commission.getValue(), commission.getPaidAt());
        return ResponseEntity.ok(result);
    }

    /**
     * Releases all PENDING commissions for a specific affiliate whose availableAt
     * has already elapsed. Transitions eligible commissions PENDING → AVAILABLE.
     * The service filters by availableAt — commissions still under chargeback hold
     * remain PENDING.
     *
     * @param affiliateId The UUID of the affiliate.
     * @return ResponseEntity with the updated commission statement so the UI can
     *         refresh without an extra round-trip.
     */
    @PostMapping("/{id}/commissions/release")
    @Operation(summary = "Liberar comissões PENDING elegíveis (availableAt já vencido) de um criador")
    @Transactional
    public ResponseEntity<AffiliateCommissionStatementDTO> releaseCommissions(@PathVariable("id") UUID affiliateId) {
        // Garantir que o criador exista (Dispara 404 se não encontrado)
        affiliateService.findById(affiliateId);

        commissionService.releaseCommissions(affiliateId);

        List<com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission> commissions = commissionService
            .findByAffiliateId(affiliateId);
        return ResponseEntity.ok(commissionMapper.toStatementDTO(commissions));
    }

	/**
	 * Obtém métricas de desempenho detalhadas de um criador específico.
	 *
	 * @param affiliateId O UUID do criador.
	 * @return ResponseEntity contendo as métricas do criador.
	 */
	@GetMapping("/{id}/metrics")
	@Operation(summary = "Obter métricas consolidadas de um criador")
	public ResponseEntity<AffiliateMetricsDTO> getMetrics(@PathVariable("id") UUID affiliateId) {
		// Garantir que o criador exista (Dispara 404 se não encontrado)
		affiliateService.findById(affiliateId);

		return ResponseEntity.ok(metricsService.getDashboardMetrics(affiliateId));
	}

	/**
	 * Obtém um resumo das métricas de todos os criadores participantes do programa.
	 *
	 * @return ResponseEntity contendo uma lista de métricas por criador.
	 */
	@GetMapping("/metrics")
	@Operation(summary = "Obter métricas consolidadas de todos os criadores")
	public ResponseEntity<List<AffiliateMetricsDTO>> getAllMetrics() {
		return ResponseEntity.ok(metricsService.getAllDashboardMetrics());
	}
}
