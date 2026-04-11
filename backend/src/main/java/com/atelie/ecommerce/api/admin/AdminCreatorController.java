package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.creator.mapper.CreatorCommissionMapper;
import com.atelie.ecommerce.api.creator.mapper.CreatorMapper;
import com.atelie.ecommerce.application.dto.creator.*;
import com.atelie.ecommerce.application.service.creator.CreatorCommissionService;
import com.atelie.ecommerce.application.service.creator.CreatorCouponService;
import com.atelie.ecommerce.application.service.creator.CreatorMetricsService;
import com.atelie.ecommerce.application.service.creator.CreatorService;
import com.atelie.ecommerce.domain.creator.model.Creator;
import com.atelie.ecommerce.domain.creator.model.CreatorCoupon;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Controller administrativo para gestão do Creator Program.
 * Acesso restrito a usuários com role ADMIN.
 */
@RestController
@RequestMapping("/api/admin/creators")
@RequiredArgsConstructor
@Tag(name = "Admin Creator", description = "Endpoints administrativos para gestão de criadores")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCreatorController {

    private final CreatorService creatorService;
    private final CreatorCouponService creatorCouponService;
    private final CreatorCommissionService commissionService;
    private final CreatorMetricsService metricsService;
    private final com.atelie.ecommerce.application.service.marketing.CouponService couponService;
    private final CreatorMapper creatorMapper;
    private final CreatorCommissionMapper commissionMapper;

    @GetMapping
    @Operation(summary = "Listar todos os criadores com paginação e filtro de status")
    public ResponseEntity<Page<CreatorDTO>> getAll(
            @RequestParam(required = false) String status,
            Pageable pageable) {
        Page<Creator> creators = creatorService.findAll(status, pageable);
        return ResponseEntity.ok(creators.map(creatorMapper::toDTO));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar criador por ID")
    public ResponseEntity<CreatorDTO> getById(@PathVariable UUID id) {
        Creator creator = creatorService.findById(id);
        return ResponseEntity.ok(creatorMapper.toDTO(creator));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Aprovar solicitação de criador e configurar taxas/cupom")
    @Transactional
    public ResponseEntity<CreatorDTO> approve(
            @PathVariable UUID id,
            @RequestBody @Valid CreatorApprovalRequest request) {
        
        // 1. Aprovar o criador no domínio e definir taxa de comissão
        Creator creator = creatorService.approve(id, request.commissionRate());
        
        // 2. Vincular o cupom manualmente conforme planejado
        if (request.couponCode() != null && !request.couponCode().isBlank()) {
            creatorCouponService.generateCouponForCreator(id, request.couponDiscountPercentage());
        }
        
        return ResponseEntity.ok(creatorMapper.toDTO(creator));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Rejeitar solicitação de criador")
    public ResponseEntity<CreatorDTO> reject(
            @PathVariable UUID id,
            @RequestBody Map<String, String> body) {
        String reason = body.get("reason");
        Creator creator = creatorService.reject(id, reason);
        return ResponseEntity.ok(creatorMapper.toDTO(creator));
    }

    @PostMapping("/{id}/suspend")
    @Operation(summary = "Suspender um criador ativo")
    public ResponseEntity<CreatorDTO> suspend(
            @PathVariable UUID id,
            @RequestBody Map<String, String> body) {
        String reason = body.get("reason");
        Creator creator = creatorService.suspend(id, reason);
        return ResponseEntity.ok(creatorMapper.toDTO(creator));
    }

    @PostMapping("/{id}/reinstate")
    @Operation(summary = "Reativar um criador suspenso")
    public ResponseEntity<CreatorDTO> reinstate(@PathVariable UUID id) {
        Creator creator = creatorService.reinstate(id);
        return ResponseEntity.ok(creatorMapper.toDTO(creator));
    }

    @PatchMapping("/{id}/commission")
    @Operation(summary = "Atualizar taxa de comissão de um criador")
    public ResponseEntity<Void> updateCommission(
            @PathVariable UUID id,
            @RequestBody Map<String, java.math.BigDecimal> body) {
        java.math.BigDecimal rate = body.get("commissionRate");
        creatorService.updateCommissionRate(id, rate);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/coupon")
    @Operation(summary = "Atualizar porcentagem de desconto do cupom do criador")
    public ResponseEntity<CreatorCouponDTO> updateCoupon(
            @PathVariable UUID id,
            @RequestBody Map<String, java.math.BigDecimal> body) {
        java.math.BigDecimal discount = body.get("discountPercentage");
        com.atelie.ecommerce.domain.creator.model.CreatorCoupon creatorCoupon = creatorCouponService.updateDiscountPercentage(id, discount);
        com.atelie.ecommerce.domain.marketing.model.Coupon coupon = couponService.findById(creatorCoupon.getCouponId())
                .orElseThrow(() -> new NotFoundException("Cupom de marketing não encontrado."));
        
        return ResponseEntity.ok(creatorMapper.toCreatorCouponDTO(creatorCoupon, coupon));
    }

    @GetMapping("/{id}/commissions")
    @Operation(summary = "Listar extrato de comissões de um criador")
    public ResponseEntity<List<CreatorCommissionDTO>> getCommissions(@PathVariable UUID id) {
        // Garantir que o criador exista (Dispara 404 se não encontrado)
        creatorService.findById(id);
        
        List<com.atelie.ecommerce.domain.creator.model.CreatorCommission> commissions = commissionService.findByCreatorId(id);
        return ResponseEntity.ok(commissionMapper.toDTOList(commissions));
    }

    @GetMapping("/{id}/metrics")
    @Operation(summary = "Obter métricas consolidadas de um criador")
    public ResponseEntity<CreatorMetricsDTO> getMetrics(@PathVariable UUID id) {
        // Garantir que o criador exista (Dispara 404 se não encontrado)
        creatorService.findById(id);
        
        return ResponseEntity.ok(metricsService.getDashboardMetrics(id));
    }
}
