package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.CouponResponseDTO;
import com.atelie.ecommerce.api.marketing.dto.CouponValidationResponse;
import com.atelie.ecommerce.api.marketing.mapper.CouponMapper;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Controller público para consulta e validação de cupons.
 */
@Slf4j
@RestController
@RequestMapping("/api/catalog/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;
    private final CouponMapper couponMapper;

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<CouponResponseDTO>> getMyCoupons(@AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        return ResponseEntity.ok(couponService.getMyCoupons(userId).stream()
                .map(couponMapper::toResponse)
                .collect(Collectors.toList()));
    }

    @GetMapping("/validate")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CouponValidationResponse> validate(
            @RequestParam String code,
            @RequestParam BigDecimal total,
            @RequestParam(required = false) List<String> items,
            @AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        CouponValidationResult result = couponService.validate(code, userId, total, items);
        return ResponseEntity.ok(couponMapper.toValidationResponse(result, total.subtract(result.discountAmount())));
    }
}
