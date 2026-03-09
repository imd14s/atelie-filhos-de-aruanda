package com.atelie.ecommerce.api.subscription;

import com.atelie.ecommerce.application.service.subscription.SubscriptionPlanService;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.service.media.MediaStorageService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

import java.util.stream.Collectors;
import com.atelie.ecommerce.api.subscription.dto.SubscriptionPlanResponse;
import com.atelie.ecommerce.api.subscription.dto.SubscriptionFrequencyRuleResponse;
import com.atelie.ecommerce.api.subscription.dto.SubscriptionPlanProductResponse;

@RestController
@RequestMapping("/api/subscription-plans")
public class SubscriptionPlanController {

    private final SubscriptionPlanService planService;
    private final MediaStorageService mediaStorageService;

    public SubscriptionPlanController(SubscriptionPlanService planService, MediaStorageService mediaStorageService) {
        this.planService = planService;
        this.mediaStorageService = mediaStorageService;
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
            @RequestPart("plan") SubscriptionPlanEntity plan,
            @RequestPart(value = "image", required = false) MultipartFile image) {
        return ResponseEntity.ok(toResponse(planService.save(plan, image)));
    }

    @PutMapping(value = "/{id}", consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    public ResponseEntity<SubscriptionPlanResponse> update(
            @PathVariable UUID id,
            @RequestPart("plan") SubscriptionPlanEntity plan,
            @RequestPart(value = "image", required = false) MultipartFile image) {
        plan.setId(id);
        return ResponseEntity.ok(toResponse(planService.save(plan, image)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        planService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private SubscriptionPlanResponse toResponse(SubscriptionPlanEntity entity) {
        if (entity == null) return null;
        return SubscriptionPlanResponse.builder()
                .id(entity.getId())
                .type(entity.getType())
                .name(entity.getName())
                .description(entity.getDescription())
                .detailedDescription(entity.getDetailedDescription())
                .imageUrl(entity.getImageUrl())
                .basePrice(entity.getBasePrice())
                .minProducts(entity.getMinProducts())
                .maxProducts(entity.getMaxProducts())
                .isCouponPack(entity.getIsCouponPack())
                .couponBundleCount(entity.getCouponBundleCount())
                .couponDiscountPercentage(entity.getCouponDiscountPercentage())
                .couponValidityDays(entity.getCouponValidityDays())
                .active(entity.getActive())
                .frequencyRules(entity.getFrequencyRules() != null ? entity.getFrequencyRules().stream()
                        .map(r -> SubscriptionFrequencyRuleResponse.builder()
                                .id(r.getId())
                                .frequency(r.getFrequency())
                                .discountPercentage(r.getDiscountPercentage())
                                .build())
                        .collect(Collectors.toList()) : java.util.Collections.emptyList())
                .products(entity.getProducts() != null ? entity.getProducts().stream()
                        .map(p -> SubscriptionPlanProductResponse.builder()
                                .productId(p.getProduct() != null ? p.getProduct().getId() : null)
                                .productName(p.getProduct() != null ? p.getProduct().getName() : null)
                                .build())
                        .collect(Collectors.toList()) : java.util.Collections.emptyList())
                .build();
    }
}
