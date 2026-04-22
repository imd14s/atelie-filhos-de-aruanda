package com.atelie.ecommerce.api.subscription;

import java.util.List;
import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionCustomizationCalculateResponse;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionCustomizationRequest;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionCustomizationResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.subscription.SubscriptionCustomizationService;
import com.atelie.ecommerce.domain.exception.ForbiddenException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionCustomizationEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionCustomizationRepository;

@RestController
@RequestMapping("/api/subscription-customizations")
@PreAuthorize("isAuthenticated()")
public class SubscriptionCustomizationController {

    private final SubscriptionCustomizationService customizationService;
    private final JpaSubscriptionCustomizationRepository customizationRepository;

    public SubscriptionCustomizationController(SubscriptionCustomizationService customizationService,
            JpaSubscriptionCustomizationRepository customizationRepository) {
        this.customizationService = customizationService;
        this.customizationRepository = customizationRepository;
    }

    @GetMapping("/{entityId}/templates")
    public ResponseEntity<List<SubscriptionCustomizationResponse>> getTemplates(@PathVariable UUID entityId) {
        return ResponseEntity.ok(customizationService.getTemplatesByPlanId(entityId));
    }

    @PostMapping("/{entityId}/customize")
    public ResponseEntity<SubscriptionCustomizationResponse> customize(
            @PathVariable UUID entityId,
            @Valid @RequestBody SubscriptionCustomizationRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        return ResponseEntity.ok(customizationService.customize(entityId, request, userId));
    }

    @GetMapping("/customize/calculate")
    public ResponseEntity<SubscriptionCustomizationCalculateResponse> calculate(
            @RequestParam UUID templateId,
            @RequestParam UUID planId,
            @RequestParam(required = false) List<UUID> selectedProductIds,
            @RequestParam(required = false) String frequency,
            @RequestParam(required = false, defaultValue = "1") Integer quantity) {
        return ResponseEntity.ok(customizationService.calculate(templateId, planId, selectedProductIds, frequency, quantity));
    }

    @PostMapping("/customize/confirm")
    public ResponseEntity<SubscriptionCustomizationResponse> confirm(
            @Valid @RequestBody SubscriptionCustomizationRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        return ResponseEntity.ok(customizationService.confirm(request, userId));
    }

    @GetMapping("/customizations")
    public ResponseEntity<List<SubscriptionCustomizationResponse>> getUserCustomizations(
            @AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        return ResponseEntity.ok(customizationService.getUserCustomizations(userId));
    }

    @GetMapping("/customizations/{entityId}")
    public ResponseEntity<SubscriptionCustomizationResponse> getCustomization(
            @PathVariable UUID entityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        
        // IDOR Protection: Verify ownership
        SubscriptionCustomizationEntity customization = customizationRepository.findById(entityId)
                .orElseThrow(() -> new NotFoundException("Personalização não encontrada"));
        
        if (customization.getUser() == null || !customization.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Acesso não autorizado a esta personalização");
        }
        
        return ResponseEntity.ok(customizationService.getCustomization(entityId, userId));
    }
}
