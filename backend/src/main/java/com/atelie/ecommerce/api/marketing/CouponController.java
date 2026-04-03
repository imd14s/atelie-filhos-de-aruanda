package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.CouponRequestDTO;
import com.atelie.ecommerce.api.marketing.dto.CouponStatusRequest;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Controller para gestão de cupons de desconto.
 * Implementa segurança Zero Trust e contratos de API profissionais.
 * Erradica vulnerabilidades IDOR e padrões anti-profissionais.
 */
@Slf4j
@RestController
@RequestMapping("/api/marketing/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<Coupon>> getAll(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(couponService.getAll(pageable));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Coupon> create(@Valid @RequestBody CouponRequestDTO request) {
        Coupon coupon = mapToEntity(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(couponService.create(coupon));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Coupon> getById(@PathVariable UUID id) {
        return couponService.findById(id)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException("Cupom não encontrado."));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Coupon> update(@PathVariable UUID id, @Valid @RequestBody CouponRequestDTO request) {
        Coupon details = mapToEntity(request);
        return ResponseEntity.ok(couponService.update(id, details));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Coupon> updateStatus(@PathVariable UUID id, @Valid @RequestBody CouponStatusRequest request) {
        Coupon coupon = couponService.findById(id)
                .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException("Cupom não encontrado."));
        coupon.setActive(request.getActive());
        return ResponseEntity.ok(couponService.update(id, coupon));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        couponService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<Coupon>> getMyCoupons(@AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        return ResponseEntity.ok(couponService.getMyCoupons(userId));
    }

    @GetMapping("/validate")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CouponValidationResult> validate(
            @RequestParam String code,
            @RequestParam BigDecimal total,
            @RequestParam(required = false) List<String> items,
            @AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        return ResponseEntity.ok(couponService.validate(code, userId, total, items));
    }

    private Coupon mapToEntity(CouponRequestDTO request) {
        Coupon coupon = new Coupon();
        coupon.setCode(request.getCode());
        coupon.setType(request.getType());
        coupon.setValue(request.getValue());
        coupon.setMinPurchaseValue(request.getMinPurchaseValue());
        coupon.setUsageLimit(request.getMaxUsage());
        coupon.setEndDate(request.getExpiresAt());
        coupon.setActive(request.isActive());
        return coupon;
    }
}
