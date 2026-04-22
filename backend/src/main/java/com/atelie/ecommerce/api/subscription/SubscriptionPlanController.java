package com.atelie.ecommerce.api.subscription;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionFrequencyRuleResponse;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionPlanProductResponse;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionPlanRequest;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionPlanResponse;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionPriceCalculateRequest;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionPriceCalculateResponse;
import com.atelie.ecommerce.application.service.subscription.SubscriptionPlanService;
import com.atelie.ecommerce.application.service.subscription.SubscriptionPriceCalculator.PriceBreakdown;
import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanTemplateEntity;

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

    @GetMapping("/{entityId}")
    public ResponseEntity<SubscriptionPlanResponse> getById(@PathVariable UUID entityId) {
        return ResponseEntity.ok(toResponse(planService.getById(entityId)));
    }

    @PostMapping(consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    public ResponseEntity<SubscriptionPlanResponse> create(
            @RequestPart("plan") SubscriptionPlanRequest request,
            @RequestPart(value = "image", required = false) MultipartFile image) {
        return ResponseEntity.ok(toResponse(planService.save(toDomain(request), image)));
    }

    @PutMapping(value = "/{entityId}", consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    public ResponseEntity<SubscriptionPlanResponse> update(
            @PathVariable UUID entityId,
            @RequestPart("plan") SubscriptionPlanRequest request,
            @RequestPart(value = "image", required = false) MultipartFile image) {
        SubscriptionPlan domain = toDomain(request);
        domain.setId(entityId);
        return ResponseEntity.ok(toResponse(planService.save(domain, image)));
    }

    @DeleteMapping("/{entityId}")
    public ResponseEntity<Void> delete(@PathVariable UUID entityId) {
        planService.delete(entityId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{entityId}/calculate")
    public ResponseEntity<SubscriptionPriceCalculateResponse> calculate(
            @PathVariable UUID entityId,
            @RequestBody SubscriptionPriceCalculateRequest request) {

        SubscriptionPlan plan = planService.getById(entityId);

        List<SubscriptionPlan.SubscriptionPlanProduct> selectedProducts = null;
        if (request.getSelectedProducts() != null && !request.getSelectedProducts().isEmpty()) {
            selectedProducts = request.getSelectedProducts().stream()
                    .map(p -> SubscriptionPlan.SubscriptionPlanProduct.builder()
                            .productId(p.getProductId())
                            .quantity(p.getQuantity())
                            .build())
                    .collect(Collectors.toList());
        }

        BigDecimal shippingCost = request.getShippingCost() != null ? request.getShippingCost() : BigDecimal.ZERO;
        Boolean includeShipping = request.getIncludeShippingInTotal() != null ? request.getIncludeShippingInTotal() : true;

        PriceBreakdown breakdown = planService.calculatePrice(
                entityId,
                request.getFrequency(),
                selectedProducts,
                shippingCost,
                includeShipping
        );

        return ResponseEntity.ok(SubscriptionPriceCalculateResponse.builder()
                .planId(plan.getId())
                .planName(plan.getName())
                .frequency(request.getFrequency())
                .basePrice(breakdown.getBasePrice())
                .productsPrice(breakdown.getProductsPrice())
                .subtotal(breakdown.getSubtotal())
                .frequencyDiscountPercentage(getDiscountPercentage(request.getFrequency()))
                .frequencyDiscountAmount(breakdown.getFrequencyDiscount())
                .subtotalWithDiscount(breakdown.getSubtotalWithDiscount())
                .adminPaysShipping(request.getAdminPaysShipping())
                .shippingCost(request.getAdminPaysShipping() != null && request.getAdminPaysShipping() ? BigDecimal.ZERO : breakdown.getShippingCost())
                .includeShippingInTotal(includeShipping)
                .finalPrice(breakdown.getFinalPrice())
                .isValid(true)
                .validationMessage(null)
                .calculatedAt(LocalDateTime.now())
                .build());
    }

    private BigDecimal getDiscountPercentage(String frequency) {
        if (frequency == null) return new BigDecimal("0.15");
        return switch (frequency.toUpperCase()) {
            case "WEEKLY" -> new BigDecimal("0.05");
            case "BIWEEKLY" -> new BigDecimal("0.10");
            case "MONTHLY" -> new BigDecimal("0.15");
            default -> new BigDecimal("0.15");
        };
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
                                .productId(p.getProductId())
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
.productId(p.getProductId())
.productName(p.getProductName())
.quantity(p.getQuantity())
.build())
.collect(Collectors.toList()) : java.util.Collections.emptyList())
.createdAt(domain.getCreatedAt())
.updatedAt(domain.getUpdatedAt())
.build();
}

@GetMapping("/{entityId}/templates")
public ResponseEntity<List<SubscriptionPlanTemplateEntity>> getTemplates(@PathVariable UUID entityId) {
return ResponseEntity.ok(planService.getTemplatesByPlanId(entityId));
}

@PostMapping("/{entityId}/templates")
public ResponseEntity<SubscriptionPlanTemplateEntity> createTemplate(
        @PathVariable UUID entityId,
        @RequestBody SubscriptionPlanTemplateEntity template) {
return ResponseEntity.ok(planService.createTemplate(entityId, template));
}

@GetMapping("/templates/{templateId}")
public ResponseEntity<SubscriptionPlanTemplateEntity> getTemplate(@PathVariable UUID templateId) {
return ResponseEntity.ok(planService.getTemplateById(templateId));
}

@PutMapping("/templates/{templateId}")
public ResponseEntity<SubscriptionPlanTemplateEntity> updateTemplate(
        @PathVariable UUID templateId,
        @RequestBody SubscriptionPlanTemplateEntity template) {
return ResponseEntity.ok(planService.updateTemplate(templateId, template));
}

@DeleteMapping("/templates/{templateId}")
public ResponseEntity<Void> deleteTemplate(@PathVariable UUID templateId) {
planService.deleteTemplate(templateId);
return ResponseEntity.noContent().build();
}
}
