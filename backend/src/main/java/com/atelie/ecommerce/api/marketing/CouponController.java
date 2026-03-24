package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.api.marketing.dto.CouponValidateRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/marketing/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;

    @GetMapping
    public List<Coupon> getAll() {
        return couponService.getAll();
    }

    @PostMapping
    public ResponseEntity<Coupon> create(@RequestBody Coupon coupon) {
        try {
            Coupon saved = couponService.create(coupon);
            return ResponseEntity.created(URI.create("/api/marketing/coupons/" + saved.getId())).body(saved);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PatchMapping("/{id}")
    public ResponseEntity<Coupon> updateStatus(@PathVariable UUID id, @RequestBody Map<String, Boolean> payload) {
        return couponService.findById(id).map(coupon -> {
            if (payload.containsKey("active")) {
                coupon.setActive(payload.get("active"));
            }
            return ResponseEntity.ok(couponService.update(id, coupon));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Coupon> update(@PathVariable UUID id, @RequestBody Coupon details) {
        try {
            return ResponseEntity.ok(couponService.update(id, details));
        } catch (java.util.NoSuchElementException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/my-coupons")
    public ResponseEntity<List<Coupon>> getMyCoupons(@RequestParam UUID userId) {
        return ResponseEntity.ok(couponService.getMyCoupons(userId));
    }

    @PostMapping("/validate")
    public ResponseEntity<?> validate(@Valid @RequestBody CouponValidateRequest request) {
        try {
            Map<String, Object> result = couponService.validate(
                    request.code(),
                    request.userId(),
                    request.cartTotal(),
                    request.productIds()
            );

            if (Boolean.TRUE.equals(result.get("valid"))) {
                return ResponseEntity.ok(result.get("coupon"));
            } else {
                return ResponseEntity.badRequest().body(Map.of("message", result.get("message")));
            }
        } catch (java.util.NoSuchElementException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        try {
            couponService.delete(id);
            return ResponseEntity.noContent().build();
        } catch (java.util.NoSuchElementException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
