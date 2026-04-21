package com.atelie.ecommerce.api.marketing;

import java.util.UUID;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.marketing.mapper.CouponMapper;
import com.atelie.ecommerce.application.dto.marketing.CouponResponseDTO;
import com.atelie.ecommerce.application.dto.marketing.CouponValidationRequest;
import com.atelie.ecommerce.application.dto.marketing.CouponValidationResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;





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
    public ResponseEntity<Page<CouponResponseDTO>> getMyCoupons(
            @AuthenticationPrincipal UserPrincipal principal,
            Pageable pageable) {
        UUID userId = UUID.fromString(principal.getId());
        return ResponseEntity.ok(couponService.getMyCoupons(userId, pageable).map(couponMapper::toResponse));
    }

    @PostMapping("/validations")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CouponValidationResponse> validate(
            @Valid @RequestBody CouponValidationRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        CouponValidationResult result = couponService.validate(
                request.code(), 
                userId, 
                request.total(), 
                request.items());
        return ResponseEntity.ok(couponMapper.toValidationResponse(result, request.total().subtract(result.discountAmount())));
    }
}
