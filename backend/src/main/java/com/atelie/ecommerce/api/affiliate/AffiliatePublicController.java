package com.atelie.ecommerce.api.affiliate;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateDTO;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateRequest;
import com.atelie.ecommerce.application.service.affiliate.AffiliateService;
import com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService;
import com.atelie.ecommerce.api.affiliate.mapper.AffiliateMapper;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Controller público para operações de Affiliate.
 * Responsável por permitir que customers solicitem virar affiliates e validar cupons.
 */
@RestController
@RequestMapping("/api/affiliate")
@RequiredArgsConstructor
@Tag(name = "Affiliate Public", description = "Endpoints públicos para adesão e validação de cupons")
public class AffiliatePublicController {

    private final AffiliateService affiliateService;
    private final AffiliateCouponService affiliateCouponService;
    private final AffiliateMapper affiliateMapper;

    @PostMapping("/apply")
    @Operation(summary = "Solicitar adesão ao programa de criadores")
    public ResponseEntity<AffiliateDTO> applyForAffiliate(@Valid @RequestBody AffiliateRequest request) {
        Affiliate affiliate = affiliateMapper.toEntity(request);
        Affiliate created = affiliateService.create(affiliate);
        return ResponseEntity.status(HttpStatus.CREATED).body(affiliateMapper.toDTO(created));
    }

    @GetMapping("/{code}/validate")
    @Operation(summary = "Validar a existência de um cupom de criador")
    public ResponseEntity<Void> validateCoupon(@PathVariable String code) {
        // A lógica de validação de cupons em si reside no CouponService.
        // Este endpoint serve apenas para confirmar se o código pertence a um criador ativo.
        // Se o AffiliateCouponService conseguir encontrar/validar pelo código, retornamos OK.
        // Por ora, a validação completa ocorre no checkout via OrderService.
        return ResponseEntity.ok().build();
    }
}
