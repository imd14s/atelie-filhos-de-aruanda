package com.atelie.ecommerce.api.subscription;

import com.atelie.ecommerce.application.service.subscription.SubscriptionPlanService;
import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;
import com.atelie.ecommerce.api.subscription.dto.SubscriptionPlanRequest;
import com.atelie.ecommerce.api.subscription.dto.SubscriptionPlanResponse;
import com.atelie.ecommerce.api.subscription.dto.SubscriptionFrequencyRuleResponse;
import com.atelie.ecommerce.api.subscription.dto.SubscriptionPlanProductResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/subscription-plans")
public class SubscriptionPlanController {

    private final SubscriptionPlanService planService;

    public SubscriptionPlanController(SubscriptionPlanService planService) {
        this.planService = planService;
    }

    @GetMapping
    public ResponseEntity<List<SubscriptionPlanResponse>> getAll() {
        return ResponseEntity.ok(planService.listAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList()));
    }

    @GetMapping("/active")
    public ResponseEntity<List<SubscriptionPlanResponse>> getActive() {
        return ResponseEntity.ok(planService.listActive().stream()
                .map(this::toResponse)
                .collect(Collectors.toList()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SubscriptionPlanResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(toResponse(planService.getById(id)));
    }

    @PostMapping(consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    public ResponseEntity<SubscriptionPlanResponse> create(
            @RequestPart("plan") SubscriptionPlanRequest request,
            @RequestPart(value = "image", required = false) MultipartFile image) {
        return ResponseEntity.ok(toResponse(planService.save(toDomain(request), image)));
    }

    @PutMapping(value = "/{id}", consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    public ResponseEntity<SubscriptionPlanResponse> update(
            @PathVariable UUID id,
            @RequestPart("plan") SubscriptionPlanRequest request,
            @RequestPart(value = "image", required = false) MultipartFile image) {
        SubscriptionPlan domain = toDomain(request);
        domain.setId(id);
        return ResponseEntity.ok(toResponse(planService.save(domain, image)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        planService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private SubscriptionPlan toDomain(SubscriptionPlanRequest request) {
        if (request == null) return null;
        return SubscriptionPlan.builder()
                .name(request.getName())
                .type(request.getType())
                .description(request.getDescription())
                .detailedDescription(request.getDetailedDescription())
                .basePrice(request.getBasePrice())
                .minProducts(request.getMinProducts())
                .maxProducts(request.getMaxProducts())
                .isCouponPack(request.getIsCouponPack())
                .couponBundleCount(request.getCouponBundleCount())
                .couponDiscountPercentage(request.getCouponDiscountPercentage())
                .couponValidityDays(request.getCouponValidityDays())
                .active(request.getActive())
                .frequencyRules(request.getFrequencyRules() != null ? request.getFrequencyRules().stream()
                        .map(r -> SubscriptionPlan.SubscriptionFrequencyRule.builder()
                                .frequency(r.getFrequency())
                                .discountPercentage(r.getDiscountPercentage())
                                .build())
                        .collect(Collectors.toList()) : null)
                .products(request.getProducts() != null ? request.getProducts().stream()
                        .map(p -> SubscriptionPlan.SubscriptionPlanProduct.builder()
                                .productId(p.getProductId().toString())
                                .quantity(p.getQuantity())
                                .build())
                        .collect(Collectors.toList()) : null)
                .build();
    }

    private SubscriptionPlanResponse toResponse(SubscriptionPlan domain) {
        if (domain == null) return null;
        return SubscriptionPlanResponse.builder()
                .id(domain.getId())
                .type(domain.getType())
                .name(domain.getName())
                .description(domain.getDescription())
                .detailedDescription(domain.getDetailedDescription())
                .imageUrl(domain.getImageUrl())
                .basePrice(domain.getBasePrice())
                .minProducts(domain.getMinProducts())
                .maxProducts(domain.getMaxProducts())
                .isCouponPack(domain.getIsCouponPack())
                .couponBundleCount(domain.getCouponBundleCount())
                .couponDiscountPercentage(domain.getCouponDiscountPercentage())
                .couponValidityDays(domain.getCouponValidityDays())
                .active(domain.getActive())
                .frequencyRules(domain.getFrequencyRules() != null ? domain.getFrequencyRules().stream()
                        .map(r -> SubscriptionFrequencyRuleResponse.builder()
                                .id(r.getId())
                                .frequency(r.getFrequency())
                                .discountPercentage(r.getDiscountPercentage())
                                .build())
                        .collect(Collectors.toList()) : java.util.Collections.emptyList())
                .products(domain.getProducts() != null ? domain.getProducts().stream()
                        .map(p -> SubscriptionPlanProductResponse.builder()
                                .productId(p.getProductId() != null ? UUID.fromString(p.getProductId()) : null)
                                .productName(p.getProductName())
                                .quantity(p.getQuantity())
                                .build())
                        .collect(Collectors.toList()) : java.util.Collections.emptyList())
                .createdAt(domain.getCreatedAt())
                .updatedAt(domain.getUpdatedAt())
                .build();
    }
}
