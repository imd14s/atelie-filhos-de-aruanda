package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.infrastructure.persistence.marketing.CouponRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/marketing/coupons")
public class CouponController {

    private final CouponRepository repository;
    private final com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantRepository variantRepository;

    public CouponController(CouponRepository repository, 
                            com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantRepository variantRepository) {
        this.repository = repository;
        this.variantRepository = variantRepository;
    }

    @GetMapping
    public List<Coupon> getAll() {
        return repository.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"));
    }

    @PostMapping
    public ResponseEntity<Coupon> create(@RequestBody Coupon coupon) {
        if (repository.findDistinctByCode(coupon.getCode()).isPresent()) {
            return ResponseEntity.badRequest().build(); // Code already exists
        }
        Coupon saved = repository.save(coupon);
        return ResponseEntity.created(URI.create("/api/marketing/coupons/" + saved.getId())).body(saved);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<Coupon> updateStatus(@PathVariable UUID id, @RequestBody Map<String, Boolean> payload) {
        return repository.findById(id).map(coupon -> {
            if (payload.containsKey("active")) {
                coupon.setActive(payload.get("active"));
            }
            return ResponseEntity.ok(repository.save(coupon));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Coupon> update(@PathVariable UUID id, @RequestBody Coupon details) {
        return repository.findById(id).map(existing -> {
            existing.setCode(details.getCode());
            existing.setType(details.getType());
            existing.setValue(details.getValue());
            existing.setUsageLimit(details.getUsageLimit());
            existing.setUsageLimitPerUser(details.getUsageLimitPerUser());
            existing.setMinPurchaseValue(details.getMinPurchaseValue());
            existing.setStartDate(details.getStartDate());
            existing.setEndDate(details.getEndDate());
            existing.setOwnerId(details.getOwnerId());
            existing.setActive(details.getActive());
            existing.setValidProductIds(details.getValidProductIds());
            return ResponseEntity.ok(repository.save(existing));
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/my-coupons")
    public ResponseEntity<List<Coupon>> getMyCoupons(@RequestParam UUID userId) {
        return ResponseEntity.ok(repository.findDistinctByOwnerIdOrOwnerIdIsNullAndActiveTrue(userId));
    }

    @PostMapping("/validate")
    public ResponseEntity<?> validate(@jakarta.validation.Valid @RequestBody com.atelie.ecommerce.api.marketing.dto.CouponValidateRequest request) {
        String code = request.code();
        java.util.UUID userId = request.userId();
        BigDecimal cartTotal = request.cartTotal();

        return repository.findDistinctByCode(code).map(coupon -> {
            // 1. Expiry
            if (coupon.getEndDate() != null && coupon.getEndDate().isBefore(java.time.LocalDateTime.now())) {
                return ResponseEntity.badRequest().body(Map.of("message", "Este cupom expirou."));
            }
            // 2. Total Usage Limit
            if (coupon.getUsageLimit() != null && coupon.getUsedCount() >= coupon.getUsageLimit()) {
                return ResponseEntity.badRequest().body(Map.of("message", "Este cupom atingiu o limite de uso."));
            }
            // 3. Min Purchase
            if (coupon.getMinPurchaseValue() != null && cartTotal.compareTo(coupon.getMinPurchaseValue()) < 0) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Valor mínimo para este cupom: R$ " + coupon.getMinPurchaseValue()));
            }
            // 4. Ownership
            if (coupon.getOwnerId() != null && !userId.equals(coupon.getOwnerId())) {
                return ResponseEntity.badRequest().body(Map.of("message", "Este cupom não está disponível para você."));
            }

            // 5. Product Restrictions
            java.util.List<UUID> validIds = coupon.getValidProductIds();
            if (validIds != null && !validIds.isEmpty()) {
                java.util.List<String> cartProductIds = request.productIds();
                if (cartProductIds == null || cartProductIds.isEmpty()) {
                    return ResponseEntity.badRequest().body(Map.of("message", "Este cupom é válido apenas para produtos específicos."));
                }

                // Resolução de Variantes para IDs de Produtos Pai
                java.util.Set<UUID> resolvedProductIds = new java.util.HashSet<>();
                for (String idStr : cartProductIds) {
                    try {
                        UUID rawId = UUID.fromString(idStr);
                        resolvedProductIds.add(rawId); // Adiciona o ID original (pode ser produto ou variante)
                        
                        // Busca se é uma variante e adiciona o ID do produto pai
                        variantRepository.findById(rawId).ifPresent(v -> {
                            if (v.getProduct() != null) {
                                resolvedProductIds.add(v.getProduct().getId());
                            }
                        });
                    } catch (Exception e) { /* Ignora IDs malformados */ }
                }

                boolean hasValidProduct = resolvedProductIds.stream()
                        .anyMatch(id -> validIds.contains(id));
                        
                if (!hasValidProduct) {
                    return ResponseEntity.badRequest().body(Map.of("message", "Este cupom não é válido para os produtos no seu carrinho."));
                }
            }

            // Success
            return ResponseEntity.ok(coupon);
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        if (repository.existsById(id)) {
            repository.deleteById(id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}
