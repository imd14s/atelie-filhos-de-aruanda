package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.CouponResponseDTO;
import com.atelie.ecommerce.api.marketing.dto.CouponValidateRequest;
import com.atelie.ecommerce.api.marketing.dto.CouponValidationResponse;
import com.atelie.ecommerce.api.marketing.mapper.CouponMapper;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/marketing/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;
    private final CouponMapper couponMapper;

    @GetMapping
    public ResponseEntity<List<CouponResponseDTO>> getAll() {
        List<CouponResponseDTO> coupons = couponService.getAll().stream()
                .map(couponMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(coupons);
    }

    @PostMapping
    public ResponseEntity<CouponResponseDTO> create(@RequestBody Coupon coupon) {
        Coupon saved = couponService.create(coupon);
        CouponResponseDTO response = couponMapper.toResponse(saved);
        return ResponseEntity.created(URI.create("/api/marketing/coupons/" + saved.getId())).body(response);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<CouponResponseDTO> updateStatus(@PathVariable UUID id, @RequestBody Map<String, Boolean> payload) {
        return couponService.findById(id).map(coupon -> {
            if (payload.containsKey("active")) {
                coupon.setActive(payload.get("active"));
            }
            return ResponseEntity.ok(couponMapper.toResponse(couponService.update(id, coupon)));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<CouponResponseDTO> update(@PathVariable UUID id, @RequestBody Coupon details) {
        Coupon updated = couponService.update(id, details);
        return ResponseEntity.ok(couponMapper.toResponse(updated));
    }

    @GetMapping("/my-coupons")
    public ResponseEntity<List<CouponResponseDTO>> getMyCoupons(@RequestParam UUID userId) {
        List<CouponResponseDTO> coupons = couponService.getMyCoupons(userId).stream()
                .map(couponMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(coupons);
    }

    @PostMapping("/validate")
    public ResponseEntity<CouponValidationResponse> validate(@Valid @RequestBody CouponValidateRequest request) {
        CouponValidationResult result = couponService.validate(
                request.code(),
                request.userId(),
                request.cartTotal(),
                request.productIds()
        );

        BigDecimal finalTotal = request.cartTotal().subtract(result.discountAmount());
        CouponValidationResponse response = couponMapper.toValidationResponse(result, finalTotal);

        if (result.valid()) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.badRequest().body(response);
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        couponService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
