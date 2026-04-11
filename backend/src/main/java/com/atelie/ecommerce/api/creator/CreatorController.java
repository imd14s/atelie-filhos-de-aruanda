package com.atelie.ecommerce.api.creator;

import com.atelie.ecommerce.application.dto.creator.*;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.creator.CreatorService;
import com.atelie.ecommerce.application.service.creator.CreatorCommissionService;
import com.atelie.ecommerce.application.service.creator.CreatorCouponService;
import com.atelie.ecommerce.application.service.creator.CreatorMetricsService;
import com.atelie.ecommerce.api.creator.mapper.CreatorMapper;
import com.atelie.ecommerce.api.creator.mapper.CreatorCommissionMapper;
import com.atelie.ecommerce.domain.creator.model.Creator;
import com.atelie.ecommerce.domain.creator.model.CreatorCoupon;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Controller para operações do Creator.
 * Responsável por fornecer dados e ações para o dashboard do próprio creator.
 * Acesso restrito a usuários com role CREATOR.
 */
@RestController
@RequestMapping("/api/creator")
@RequiredArgsConstructor
@Tag(name = "Creator Dashboard", description = "Endpoints para o dashboard do criador logado")
@PreAuthorize("hasRole('CREATOR')")
public class CreatorController {

    private final CreatorService creatorService;
    private final CreatorCommissionService commissionService;
    private final CreatorMetricsService metricsService;
    private final CreatorCouponService creatorCouponService;
    private final com.atelie.ecommerce.application.service.marketing.CouponService couponService;
    private final CreatorMapper creatorMapper;
    private final CreatorCommissionMapper commissionMapper;

    @GetMapping("/profile")
    @Operation(summary = "Obter perfil do criador logado")
    public ResponseEntity<CreatorDTO> getProfile(@AuthenticationPrincipal UserPrincipal principal) {
        Creator creator = creatorService.findByUserId(UUID.fromString(principal.getId()));
        return ResponseEntity.ok(creatorMapper.toDTO(creator));
    }

    @GetMapping("/metrics")
    @Operation(summary = "Obter métricas consolidadas do dashboard")
    public ResponseEntity<CreatorMetricsDTO> getMetrics(@AuthenticationPrincipal UserPrincipal principal) {
        Creator creator = creatorService.findByUserId(UUID.fromString(principal.getId()));
        return ResponseEntity.ok(metricsService.getDashboardMetrics(creator.getId()));
    }

    @GetMapping("/commissions")
    @Operation(summary = "Listar extrato de comissões")
    public ResponseEntity<List<CreatorCommissionDTO>> getCommissions(@AuthenticationPrincipal UserPrincipal principal) {
        Creator creator = creatorService.findByUserId(UUID.fromString(principal.getId()));
        var commissions = commissionService.findByCreatorId(creator.getId());
        return ResponseEntity.ok(commissionMapper.toDTOList(commissions));
    }

    @GetMapping("/coupon")
    @Operation(summary = "Obter detalhes do cupom ativo do criador")
    public ResponseEntity<CreatorCouponDTO> getCoupon(@AuthenticationPrincipal UserPrincipal principal) {
        Creator creator = creatorService.findByUserId(UUID.fromString(principal.getId()));
        com.atelie.ecommerce.domain.creator.model.CreatorCoupon creatorCoupon = creatorCouponService.findByCreatorId(creator.getId());
        com.atelie.ecommerce.domain.marketing.model.Coupon coupon = couponService.findById(creatorCoupon.getCouponId())
                .orElseThrow(() -> new NotFoundException("Cupom de marketing não encontrado."));
        
        return ResponseEntity.ok(creatorMapper.toCreatorCouponDTO(creatorCoupon, coupon));
    }

    @PostMapping("/support/message")
    @Operation(summary = "Enviar mensagem para o suporte administrativo")
    public ResponseEntity<Void> sendMessage(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreatorSupportMessageRequest request) {
        // TODO: Implementar CreatorSupportMessageService quando necessário
        // Por ora, apenas registramos a intenção ou salvamos em log
        return ResponseEntity.accepted().build();
    }
}
