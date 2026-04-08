package com.atelie.ecommerce.application.service.subscription;

import com.atelie.ecommerce.application.dto.subscription.SubscriptionCustomizationCalculateResponse;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionCustomizationRequest;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionCustomizationResponse;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionCustomizationEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanTemplateEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionCustomizationRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionPlanRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionPlanTemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SubscriptionCustomizationService {

    private final JpaSubscriptionPlanTemplateRepository templateRepository;
    private final JpaSubscriptionCustomizationRepository customizationRepository;
    private final JpaSubscriptionPlanRepository planRepository;
    private final JpaUserRepository jpaUserRepository;
    private final UserRepository userRepository;
    private final SubscriptionPriceCalculator priceCalculator;

    @Transactional(readOnly = true)
    public List<SubscriptionCustomizationResponse> getTemplatesByPlanId(UUID planId) {
        List<SubscriptionPlanTemplateEntity> templates = templateRepository.findByPlanIdAndActiveTrue(planId);
        
        return templates.stream()
                .map(this::toTemplateResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public SubscriptionCustomizationResponse customize(UUID planId, SubscriptionCustomizationRequest request, UUID userId) {
        SubscriptionPlanEntity plan = planRepository.findById(planId)
                .orElseThrow(() -> new NotFoundException("Plano não encontrado"));

        SubscriptionPlanTemplateEntity template = templateRepository.findByPlanIdAndActiveTrueAndId(planId, request.getTemplateId())
                .orElseThrow(() -> new NotFoundException("Template não encontrado para este plano"));

        validateCustomization(request, template);

        userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));

        UserEntity userEntity = jpaUserRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));

        SubscriptionCustomizationEntity customization = new SubscriptionCustomizationEntity();
        customization.setUser(userEntity);
        customization.setTemplate(template);
        customization.setPlan(plan);
        customization.setFrequency(request.getFrequency());
        customization.setQuantity(request.getQuantity());
        customization.setNotes(request.getNotes());
        customization.setStatus(SubscriptionCustomizationEntity.SubscriptionCustomizationStatus.DRAFT);

        if (request.getSelectedProductIds() != null && !request.getSelectedProductIds().isEmpty()) {
            customization.setSelectedProductIds(
                    request.getSelectedProductIds().stream()
                            .map(UUID::toString)
                            .collect(Collectors.joining(","))
            );
        }

        customization = customizationRepository.save(customization);
        return toCustomizationResponse(customization, template);
    }

    @Transactional(readOnly = true)
    public SubscriptionCustomizationCalculateResponse calculate(
            UUID templateId,
            UUID planId,
            List<UUID> selectedProductIds,
            String frequency,
            Integer quantity) {

        SubscriptionPlanTemplateEntity template = templateRepository.findByPlanIdAndActiveTrueAndId(planId, templateId)
                .orElseThrow(() -> new NotFoundException("Template não encontrado"));

        SubscriptionPlanEntity plan = planRepository.findById(planId)
                .orElseThrow(() -> new NotFoundException("Plano não encontrado"));

        SubscriptionCustomizationCalculateResponse response = new SubscriptionCustomizationCalculateResponse();
        response.setTemplateId(templateId);
        response.setPlanId(planId);
        response.setPlanName(plan.getName());
        response.setPlanImageUrl(plan.getImageUrl());
        response.setMinProducts(template.getMinProducts());
        response.setMaxProducts(template.getMaxProducts());
        response.setAvailableFrequencies(splitString(template.getAvailableFrequencies()));
        response.setSelectedProductIds(selectedProductIds);
        response.setFrequency(frequency);
        response.setQuantity(quantity != null ? quantity : 1);

        BigDecimal basePrice = template.getBasePrice() != null ? template.getBasePrice() : BigDecimal.ZERO;
        BigDecimal productsPrice = calculateProductsPrice(selectedProductIds);
        BigDecimal discountPercentage = calculateDiscountPercentage(frequency);
        BigDecimal discountAmount = productsPrice.multiply(discountPercentage);
        BigDecimal shippingCost = BigDecimal.ZERO;
        BigDecimal finalPrice = basePrice.add(productsPrice).subtract(discountAmount).add(shippingCost);

        response.setBasePrice(basePrice);
        response.setProductsPrice(productsPrice);
        response.setDiscountPercentage(discountPercentage.multiply(new BigDecimal("100")));
        response.setDiscountAmount(discountAmount);
        response.setShippingCost(shippingCost);
        response.setFinalPrice(finalPrice);

        boolean isValid = validateProductCount(selectedProductIds, template);
        response.setIsValid(isValid);
        if (!isValid) {
            if (selectedProductIds == null || selectedProductIds.size() < template.getMinProducts()) {
                response.setValidationMessage("Mínimo de " + template.getMinProducts() + " produtos necessário");
            } else if (selectedProductIds.size() > template.getMaxProducts()) {
                response.setValidationMessage("Máximo de " + template.getMaxProducts() + " produtos permitido");
            }
        } else {
            response.setValidationMessage("Personalização válida");
        }

        return response;
    }

    @Transactional
    public SubscriptionCustomizationResponse confirm(SubscriptionCustomizationRequest request, UUID userId) {
        SubscriptionPlanEntity plan = planRepository.findById(request.getPlanId())
                .orElseThrow(() -> new NotFoundException("Plano não encontrado"));

        SubscriptionPlanTemplateEntity template = templateRepository.findByPlanIdAndActiveTrueAndId(request.getPlanId(), request.getTemplateId())
                .orElseThrow(() -> new NotFoundException("Template não encontrado"));

        validateCustomization(request, template);

        UserEntity userEntity = jpaUserRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));

        SubscriptionCustomizationEntity customization = new SubscriptionCustomizationEntity();
        customization.setUser(userEntity);
        customization.setTemplate(template);
        customization.setPlan(plan);
        customization.setFrequency(request.getFrequency());
        customization.setQuantity(request.getQuantity());
        customization.setNotes(request.getNotes());
        customization.setStatus(SubscriptionCustomizationEntity.SubscriptionCustomizationStatus.CONFIRMED);

        if (request.getSelectedProductIds() != null && !request.getSelectedProductIds().isEmpty()) {
            customization.setSelectedProductIds(
                    request.getSelectedProductIds().stream()
                            .map(UUID::toString)
                            .collect(Collectors.joining(","))
            );
        }

        customization = customizationRepository.save(customization);
        return toCustomizationResponse(customization, template);
    }

    @Transactional(readOnly = true)
    public List<SubscriptionCustomizationResponse> getUserCustomizations(UUID userId) {
        List<SubscriptionCustomizationEntity> customizations = customizationRepository.findByUserId(userId);
        return customizations.stream()
                .map(this::toFullResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public SubscriptionCustomizationResponse getCustomization(UUID id, UUID userId) {
        SubscriptionCustomizationEntity customization = customizationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Personalização não encontrada"));
        return toFullResponse(customization);
    }

    private void validateCustomization(SubscriptionCustomizationRequest request, SubscriptionPlanTemplateEntity template) {
        List<UUID> selectedProducts = request.getSelectedProductIds();
        if (selectedProducts == null || selectedProducts.isEmpty()) {
            if (template.getMinProducts() > 0) {
                throw new BusinessException("Mínimo de " + template.getMinProducts() + " produtos necessário");
            }
        } else if (selectedProducts.size() < template.getMinProducts()) {
            throw new BusinessException("Mínimo de " + template.getMinProducts() + " produtos necessário");
        } else if (selectedProducts.size() > template.getMaxProducts()) {
            throw new BusinessException("Máximo de " + template.getMaxProducts() + " produtos permitido");
        }

        if (template.getAvailableFrequencies() != null && !template.getAvailableFrequencies().isEmpty()) {
            List<String> availableFrequencies = splitString(template.getAvailableFrequencies());
            if (request.getFrequency() != null && !availableFrequencies.contains(request.getFrequency())) {
                throw new BusinessException("Frequência não disponível para este plano");
            }
        }
    }

    private BigDecimal calculateProductsPrice(List<UUID> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return BigDecimal.ZERO;
        }

        return productIds.stream()
                .map(planRepository::findById)
                .filter(java.util.Optional::isPresent)
                .map(java.util.Optional::get)
                .map(SubscriptionPlanEntity::getBasePrice)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal calculateDiscountPercentage(String frequency) {
        if (frequency == null) {
            return BigDecimal.ZERO;
        }

        return switch (frequency.toUpperCase()) {
            case "WEEKLY" -> new BigDecimal("0.05");
            case "BIWEEKLY" -> new BigDecimal("0.10");
            case "MONTHLY" -> new BigDecimal("0.15");
            default -> BigDecimal.ZERO;
        };
    }

    private boolean validateProductCount(List<UUID> selectedProductIds, SubscriptionPlanTemplateEntity template) {
        if (selectedProductIds == null || selectedProductIds.isEmpty()) {
            return template.getMinProducts() == 0;
        }
        return selectedProductIds.size() >= template.getMinProducts() &&
                selectedProductIds.size() <= template.getMaxProducts();
    }

    private List<String> splitString(String value) {
        if (value == null || value.isEmpty()) {
            return new ArrayList<>();
        }
        return List.of(value.split(","));
    }

    private SubscriptionCustomizationResponse toTemplateResponse(SubscriptionPlanTemplateEntity template) {
        SubscriptionCustomizationResponse response = new SubscriptionCustomizationResponse();
        response.setId(template.getId());
        response.setTemplateId(template.getId());
        response.setPlanId(template.getPlan() != null ? template.getPlan().getId() : null);
        response.setMinProducts(template.getMinProducts());
        response.setMaxProducts(template.getMaxProducts());
        response.setAvailableFrequencies(splitString(template.getAvailableFrequencies()));
        response.setBasePrice(template.getBasePrice());
        return response;
    }

    private SubscriptionCustomizationResponse toCustomizationResponse(
            SubscriptionCustomizationEntity customization,
            SubscriptionPlanTemplateEntity template) {
        SubscriptionCustomizationResponse response = new SubscriptionCustomizationResponse();
        response.setId(customization.getId());
        response.setUserId(customization.getUser() != null ? customization.getUser().getId() : null);
        response.setTemplateId(template.getId());
        response.setPlanId(customization.getPlan() != null ? customization.getPlan().getId() : null);
        response.setFrequency(customization.getFrequency());
        response.setQuantity(customization.getQuantity());
        response.setStatus(customization.getStatus().name());
        response.setNotes(customization.getNotes());
        response.setCreatedAt(customization.getCreatedAt());
        response.setUpdatedAt(customization.getUpdatedAt());
        response.setMinProducts(template.getMinProducts());
        response.setMaxProducts(template.getMaxProducts());
        response.setAvailableFrequencies(splitString(template.getAvailableFrequencies()));

        if (customization.getSelectedProductIds() != null && !customization.getSelectedProductIds().isBlank()) {
            response.setSelectedProductIds(
                    java.util.Arrays.stream(customization.getSelectedProductIds().trim().split(","))
                            .map(s -> UUID.fromString(s.trim()))
                            .collect(Collectors.toList())
            );
        }

        return response;
    }

    private SubscriptionCustomizationResponse toFullResponse(SubscriptionCustomizationEntity customization) {
        SubscriptionPlanTemplateEntity template = customization.getTemplate();
        SubscriptionCustomizationResponse response = toCustomizationResponse(customization, template);

        if (customization.getCalculatedTotal() != null) {
            response.setCalculatedTotal(customization.getCalculatedTotal());
        }
        if (customization.getBasePrice() != null) {
            response.setBasePrice(customization.getBasePrice());
        }
        if (customization.getDiscountAmount() != null) {
            response.setDiscountAmount(customization.getDiscountAmount());
        }
        if (customization.getShippingCost() != null) {
            response.setShippingCost(customization.getShippingCost());
        }

        if (customization.getPlan() != null) {
            response.setPlanName(customization.getPlan().getName());
            response.setPlanImageUrl(customization.getPlan().getImageUrl());
        }

        return response;
    }
}
