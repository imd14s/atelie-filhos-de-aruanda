package com.atelie.ecommerce.application.service.subscription;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;

@Slf4j
@Service
public class SubscriptionPriceCalculator {

    private static final BigDecimal WEEKLY_DISCOUNT = new BigDecimal("0.05");   // 5%
    private static final BigDecimal BIWEEKLY_DISCOUNT = new BigDecimal("0.10");  // 10%
    private static final BigDecimal MONTHLY_DISCOUNT = new BigDecimal("0.15");  // 15%

    public BigDecimal calculatePrice(
            SubscriptionPlan plan,
            String frequency,
            List<SubscriptionPlan.SubscriptionPlanProduct> selectedProducts,
            BigDecimal shippingCost,
            Boolean includeShippingInTotal) {

        BigDecimal basePrice = plan.getBasePrice() != null ? plan.getBasePrice() : BigDecimal.ZERO;
        BigDecimal productsPrice = calculateProductsPrice(selectedProducts);
        BigDecimal totalBeforeDiscount = basePrice.add(productsPrice);

        BigDecimal frequencyDiscount = calculateFrequencyDiscount(frequency, totalBeforeDiscount);
        BigDecimal totalWithDiscount = totalBeforeDiscount.subtract(frequencyDiscount);

        BigDecimal finalPrice = totalWithDiscount;
        if (Boolean.TRUE.equals(includeShippingInTotal) && shippingCost != null) {
            finalPrice = finalPrice.add(shippingCost);
        }

        return finalPrice.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateProductsPrice(List<SubscriptionPlan.SubscriptionPlanProduct> products) {
        if (products == null || products.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return products.stream()
                .map(product -> {
                    BigDecimal price = product.getPrice() != null ? product.getPrice() : BigDecimal.ZERO;
                    int quantity = product.getQuantity() != null ? product.getQuantity() : 1;
                    return price.multiply(BigDecimal.valueOf(quantity));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal calculateFrequencyDiscount(String frequency, BigDecimal subtotal) {
        BigDecimal discountPercentage = MONTHLY_DISCOUNT;
        
        if (frequency != null) {
            switch (frequency.toUpperCase()) {
                case "WEEKLY":
                    discountPercentage = WEEKLY_DISCOUNT;
                    break;
                case "BIWEEKLY":
                    discountPercentage = BIWEEKLY_DISCOUNT;
                    break;
                case "MONTHLY":
                    discountPercentage = MONTHLY_DISCOUNT;
                    break;
                default:
                    discountPercentage = MONTHLY_DISCOUNT;
            }
        }

        return subtotal.multiply(discountPercentage).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateShippingCost(
            String cep,
            BigDecimal productWeight,
            String shippingProvider,
            String shippingService) {
        
        if (cep == null || cep.isBlank()) {
            log.warn("[PRICE-CALC] CEP não informado, retornando custo zero");
            return BigDecimal.ZERO;
        }

        log.info("[PRICE-CALC] Calculando frete para CEP: {}, Provider: {}, Service: {}", 
                cep, shippingProvider, shippingService);

        return BigDecimal.ZERO;
    }

    public PriceBreakdown getPriceBreakdown(
            SubscriptionPlan plan,
            String frequency,
            List<SubscriptionPlan.SubscriptionPlanProduct> selectedProducts,
            BigDecimal shippingCost,
            Boolean includeShippingInTotal) {

        BigDecimal basePrice = plan.getBasePrice() != null ? plan.getBasePrice() : BigDecimal.ZERO;
        BigDecimal productsPrice = calculateProductsPrice(selectedProducts);
        BigDecimal subtotal = basePrice.add(productsPrice);
        BigDecimal discount = calculateFrequencyDiscount(frequency, subtotal);
        BigDecimal subtotalWithDiscount = subtotal.subtract(discount);

        BigDecimal finalPrice = subtotalWithDiscount;
        if (Boolean.TRUE.equals(includeShippingInTotal) && shippingCost != null) {
            finalPrice = finalPrice.add(shippingCost);
        }

        return PriceBreakdown.builder()
                .basePrice(basePrice)
                .productsPrice(productsPrice)
                .subtotal(subtotal)
                .frequencyDiscount(discount)
                .subtotalWithDiscount(subtotalWithDiscount)
                .shippingCost(shippingCost != null ? shippingCost : BigDecimal.ZERO)
                .finalPrice(finalPrice.setScale(2, RoundingMode.HALF_UP))
                .frequency(frequency)
                .build();
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class PriceBreakdown {
        private BigDecimal basePrice;
        private BigDecimal productsPrice;
        private BigDecimal subtotal;
        private BigDecimal frequencyDiscount;
        private BigDecimal subtotalWithDiscount;
        private BigDecimal shippingCost;
        private BigDecimal finalPrice;
        private String frequency;
    }
}