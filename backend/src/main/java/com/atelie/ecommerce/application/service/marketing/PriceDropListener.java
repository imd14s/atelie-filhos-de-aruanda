package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.catalog.event.ProductSavedEvent;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class PriceDropListener {

    private final JpaProductRepository productRepository;
    private final PriceDropNotificationService notificationService;

    @EventListener
    @Transactional
    public void onProductSaved(ProductSavedEvent event) {
        if (event.isNew()) {
            return;
        }

        productRepository.findById(event.productId()).ifPresent(product -> {
            BigDecimal currentPrice = product.getPrice();
            BigDecimal lastNotifiedPrice = product.getLastNotifiedPrice();

            if (lastNotifiedPrice == null) {
                product.setLastNotifiedPrice(currentPrice);
                productRepository.save(product);
                return;
            }

            // Verifica se a mudança de preço foi devido à troca de variante principal
            // Se for, NÃO dispara alerta - apenas atualiza a referência
            if (priceChangedDueToMainVariantSwap(product, lastNotifiedPrice)) {
                log.debug("Mudança de variante principal detectada para o produto {}. Atualizando referência de preço para {}.",
                    product.getName(), currentPrice);
                product.setLastNotifiedPrice(currentPrice);
                productRepository.save(product);
                return;
            }

            // Verificar se houve queda de preço real (não apenas troca de variante)
            if (currentPrice.compareTo(lastNotifiedPrice) < 0) {
                log.info("Queda de preço detectada para o produto {}: {} -> {}. Iniciando notificações.",
                    product.getName(), lastNotifiedPrice, currentPrice);

                notificationService.notifyPriceDrop(product);

                product.setLastNotifiedPrice(currentPrice);
                productRepository.save(product);
            } else if (currentPrice.compareTo(lastNotifiedPrice) > 0) {
                product.setLastNotifiedPrice(currentPrice);
                productRepository.save(product);
            }
        });
    }

    /**
     * Verifica se a mudança no preço do produto foi causada apenas pela troca da variante principal.
     * Compara o preço de CADA variante com seu valor anterior para detectar mudança real de preço.
     */
    private boolean priceChangedDueToMainVariantSwap(ProductEntity product, BigDecimal lastNotifiedPrice) {
        if (product.getVariants() == null || product.getVariants().isEmpty()) {
            return false;
        }

        // Encontra a variante principal atual
        ProductVariantEntity currentMainVariant = product.getVariants().stream()
            .filter(v -> v.getIsMain() != null && v.getIsMain())
            .findFirst()
            .orElse(null);

        if (currentMainVariant == null) {
            return false;
        }

        // Se o preço da variante principal atual for DIFERENTE do lastNotifiedPrice,
        // então houve mudança REAL de preço (não apenas troca de variante)
        BigDecimal mainVariantPrice = currentMainVariant.getPrice();
        if (mainVariantPrice == null) {
            return false;
        }

        // Se o preço da variante principal for IGUAL ao lastNotifiedPrice,
        // significa que a diferença foi apenas troca de variante principal
        return mainVariantPrice.compareTo(lastNotifiedPrice) == 0;
    }
}
