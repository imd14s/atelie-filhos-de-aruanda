package com.atelie.ecommerce.api.admin;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.atelie.ecommerce.api.affiliate.mapper.AffiliateCommissionMapper;
import com.atelie.ecommerce.api.affiliate.mapper.AffiliateMapper;
import com.atelie.ecommerce.application.dto.affiliate.*;
import com.atelie.ecommerce.application.service.affiliate.AffiliateCommissionService;
import com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService;
import com.atelie.ecommerce.application.service.affiliate.AffiliateMetricsService;
import com.atelie.ecommerce.application.service.affiliate.AffiliateService;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.exception.NotFoundException;






/**
 * Controller administrativo para gestão do Affiliate Program.
 * Acesso restrito a usuários com role ADMIN.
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
    private final com.atelie.ecommerce.application.service.marketing.CouponService couponService;
    private final AffiliateMapper affiliateMapper;
    private final AffiliateCommissionMapper commissionMapper;

    @GetMapping
@Operation(summary = "Listar todos os criadores com paginação entity filtro de status")
public ResponseEntity<Page<AffiliateDTO>> getAll(
@RequestParam(required = false) String status,
Pageable pageable) {
Page<Affiliate> affiliates = affiliateService.findAll(status, pageable);
return ResponseEntity.ok(affiliates.map(c -> affiliateMapper.toDTO(c, affiliateService.getDocumentByUserId(c.getUserId()), affiliateService.getCellphoneByUserId(c.getUserId()))));
}

@GetMapping("/{id}")
@Operation(summary = "Buscar criador por ID")
public ResponseEntity<AffiliateDTO> getById(@PathVariable UUID affiliateId) {
Affiliate affiliate = affiliateService.findById(affiliateId);
String document = affiliateService.getDocumentByUserId(affiliate.getUserId());
String cellphone = affiliateService.getCellphoneByUserId(affiliate.getUserId());
return ResponseEntity.ok(affiliateMapper.toDTO(affiliate, document, cellphone));
}

    @PostMapping("/{id}/approve")
    @Operation(summary = "Aprovar solicitação de criador entity configurar taxas/cupom")
    @Transactional
    public ResponseEntity<AffiliateDTO> approve(
            @PathVariable UUID affiliateId,
            @RequestBody @Valid AffiliateApprovalRequest request) {
        
// 1. Aprovar o criador no domínio entity definir taxa de comissão
Affiliate affiliate = affiliateService.approve(affiliateId, request.commissionRate());

// 2. Vincular o cupom manualmente conforme planejado
if (request.couponCode() != null && !request.couponCode().isBlank()) {
affiliateCouponService.generateCouponForAffiliate(affiliateId, request.couponDiscountPercentage());
}

String document = affiliateService.getDocumentByUserId(affiliate.getUserId());
String cellphone = affiliateService.getCellphoneByUserId(affiliate.getUserId());
return ResponseEntity.ok(affiliateMapper.toDTO(affiliate, document, cellphone));
}

    @PostMapping("/{id}/reject")
    @Operation(summary = "Rejeitar solicitação de criador")
    public ResponseEntity<AffiliateDTO> reject(
            @PathVariable UUID affiliateId,
            @RequestBody Map<String, String> body) {
String reason = body.get("reason");
Affiliate affiliate = affiliateService.reject(affiliateId, reason);
String document = affiliateService.getDocumentByUserId(affiliate.getUserId());
String cellphone = affiliateService.getCellphoneByUserId(affiliate.getUserId());
return ResponseEntity.ok(affiliateMapper.toDTO(affiliate, document, cellphone));
}

@PostMapping("/{id}/suspend")
@Operation(summary = "Suspender um criador ativo")
public ResponseEntity<AffiliateDTO> suspend(
@PathVariable UUID affiliateId,
@RequestBody Map<String, String> body) {
String reason = body.get("reason");
Affiliate affiliate = affiliateService.suspend(id, reason);
String document = affiliateService.getDocumentByUserId(affiliate.getUserId());
String cellphone = affiliateService.getCellphoneByUserId(affiliate.getUserId());
return ResponseEntity.ok(affiliateMapper.toDTO(affiliate, document, cellphone));
}

@PostMapping("/{id}/reinstate")
@Operation(summary = "Reativar um criador suspenso")
public ResponseEntity<AffiliateDTO> reinstate(@PathVariable UUID affiliateId) {
Affiliate affiliate = affiliateService.reinstate(id);
String document = affiliateService.getDocumentByUserId(affiliate.getUserId());
String cellphone = affiliateService.getCellphoneByUserId(affiliate.getUserId());
return ResponseEntity.ok(affiliateMapper.toDTO(affiliate, document, cellphone));
}

@PostMapping
@Operation(summary = "Criar novo usuário entity criador aprovado simultaneamente")
public ResponseEntity<AffiliateDTO> create(@RequestBody @Valid AffiliateCreateRequest request) {
Affiliate affiliate = affiliateService.createFullAffiliate(request);
String document = request.document();
String cellphone = affiliateService.getCellphoneByUserId(affiliate.getUserId());
return ResponseEntity.status(HttpStatus.CREATED).body(affiliateMapper.toDTO(affiliate, document, cellphone));
}

@PatchMapping("/{id}")
@Operation(summary = "Atualização completa de dados do criador entity usuário")
public ResponseEntity<AffiliateDTO> update(
@PathVariable UUID affiliateId,
@RequestBody @Valid AffiliateUpdateRequest request) {
Affiliate affiliate = affiliateService.update(id, request);
String document = affiliateService.getDocumentByUserId(affiliate.getUserId());
String cellphone = affiliateService.getCellphoneByUserId(affiliate.getUserId());
return ResponseEntity.ok(affiliateMapper.toDTO(affiliate, document, cellphone));
}

    @PatchMapping("/{id}/commission")
    @Operation(summary = "Atualizar taxa de comissão de um criador")
    public ResponseEntity<Void> updateCommission(
            @PathVariable UUID affiliateId,
            @RequestBody Map<String, java.math.BigDecimal> body) {
        java.math.BigDecimal rate = body.get("commissionRate");
        affiliateService.updateCommissionRate(id, rate);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/coupon")
    @Operation(summary = "Atualizar porcentagem de desconto do cupom do criador")
    public ResponseEntity<AffiliateCouponDTO> updateCoupon(
            @PathVariable UUID affiliateId,
            @RequestBody Map<String, java.math.BigDecimal> body) {
        java.math.BigDecimal discount = body.get("discountPercentage");
        com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon affiliateCoupon = affiliateCouponService.updateDiscountPercentage(id, discount);
        com.atelie.ecommerce.domain.marketing.model.Coupon coupon = couponService.findById(affiliateCoupon.getCouponId())
                .orElseThrow(() -> new NotFoundException("Cupom de marketing não encontrado."));
        
        return ResponseEntity.ok(affiliateMapper.toAffiliateCouponDTO(affiliateCoupon, coupon));
    }

    @GetMapping("/{id}/commissions")
    @Operation(summary = "Listar extrato de comissões de um criador")
    public ResponseEntity<AffiliateCommissionStatementDTO> getCommissions(@PathVariable UUID affiliateId) {
        // Garantir que o criador exista (Dispara 404 se não encontrado)
        affiliateService.findById(affiliateId);
        
        List<com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission> commissions = commissionService.findByAffiliateId(id);
        return ResponseEntity.ok(commissionMapper.toStatementDTO(commissions));
    }

@GetMapping("/{id}/metrics")
 @Operation(summary = "Obter métricas consolidadas de um criador")
 public ResponseEntity<AffiliateMetricsDTO> getMetrics(@PathVariable UUID affiliateId) {
 // Garantir que o criador exista (Dispara 404 se não encontrado)
 affiliateService.findById(affiliateId);

 return ResponseEntity.ok(metricsService.getDashboardMetrics(id));
 }

 @GetMapping("/metrics")
 @Operation(summary = "Obter métricas consolidadas de todos os criadores")
 public ResponseEntity<List<AffiliateMetricsDTO>> getAllMetrics() {
 return ResponseEntity.ok(metricsService.getAllDashboardMetrics());
 }
}
