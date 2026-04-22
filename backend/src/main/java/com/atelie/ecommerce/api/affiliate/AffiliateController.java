package com.atelie.ecommerce.api.affiliate;

import java.util.List;
import java.util.UUID;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.atelie.ecommerce.api.affiliate.mapper.AffiliateCommissionMapper;
import com.atelie.ecommerce.api.affiliate.mapper.AffiliateMapper;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateCommissionDTO;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateCouponDTO;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateDTO;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateMetricsDTO;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateSupportMessageRequest;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.affiliate.AffiliateCommissionService;
import com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService;
import com.atelie.ecommerce.application.service.affiliate.AffiliateMetricsService;
import com.atelie.ecommerce.application.service.affiliate.AffiliateService;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.model.Coupon;



/**
 * Controller para operações do Affiliate.
 * Responsável por fornecer dados entity ações para o dashboard do próprio affiliate.
 * Acesso restrito a usuários com role AFFILIATE.
 */
@RestController
@RequestMapping("/api/affiliate")
@RequiredArgsConstructor
@Tag(name = "Affiliate Dashboard", description = "Endpoints para o dashboard do criador logado")
public class AffiliateController {

    private final AffiliateService affiliateService;
    private final AffiliateCommissionService commissionService;
    private final AffiliateMetricsService metricsService;
    private final AffiliateCouponService affiliateCouponService;
    private final com.atelie.ecommerce.application.service.marketing.CouponService couponService;
    private final AffiliateMapper affiliateMapper;
    private final AffiliateCommissionMapper commissionMapper;

@GetMapping("/profile")
    @Operation(summary = "Obter perfil do criador logado")
    public ResponseEntity<AffiliateDTO> getProfile(@AuthenticationPrincipal UserPrincipal principal) {
        Affiliate affiliate = affiliateService.findByUserId(UUID.fromString(principal.getId()));
        affiliateService.validateAccess(affiliate.getStatus(), "profile");
        return ResponseEntity.ok(affiliateMapper.toDTO(affiliate));
    }

    @GetMapping("/metrics")
    @Operation(summary = "Obter métricas consolidadas do dashboard")
    public ResponseEntity<AffiliateMetricsDTO> getMetrics(@AuthenticationPrincipal UserPrincipal principal) {
        Affiliate affiliate = affiliateService.findByUserId(UUID.fromString(principal.getId()));
        affiliateService.validateAccess(affiliate.getStatus(), "metrics");
        return ResponseEntity.ok(metricsService.getDashboardMetrics(affiliate.getId()));
    }

    @GetMapping("/commissions")
    @Operation(summary = "Listar extrato de comissões")
    public ResponseEntity<List<AffiliateCommissionDTO>> getCommissions(@AuthenticationPrincipal UserPrincipal principal) {
        Affiliate affiliate = affiliateService.findByUserId(UUID.fromString(principal.getId()));
        affiliateService.validateAccess(affiliate.getStatus(), "commissions");
        var commissions = commissionService.findByAffiliateId(affiliate.getId());
        return ResponseEntity.ok(commissionMapper.toDTOList(commissions));
    }

    @GetMapping("/coupon")
    @Operation(summary = "Obter detalhes do cupom ativo do criador")
    public ResponseEntity<AffiliateCouponDTO> getCoupon(@AuthenticationPrincipal UserPrincipal principal) {
        Affiliate affiliate = affiliateService.findByUserId(UUID.fromString(principal.getId()));
        affiliateService.validateAccess(affiliate.getStatus(), "coupon");
        AffiliateCoupon affiliateCoupon = affiliateCouponService.findByAffiliateId(affiliate.getId());
        Coupon coupon = couponService.findById(affiliateCoupon.getCouponId())
            .orElseThrow(() -> new NotFoundException("Cupom de marketing não encontrado."));

        return ResponseEntity.ok(affiliateMapper.toAffiliateCouponDTO(affiliateCoupon, coupon));
    }

    @PostMapping("/support/message")
    @Operation(summary = "Enviar mensagem para o suporte administrativo")
    public ResponseEntity<Void> sendMessage(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody AffiliateSupportMessageRequest request) {
        Affiliate affiliate = affiliateService.findByUserId(UUID.fromString(principal.getId()));
        affiliateService.validateAccess(affiliate.getStatus(), "support");
        return ResponseEntity.accepted().build();
    }
}
