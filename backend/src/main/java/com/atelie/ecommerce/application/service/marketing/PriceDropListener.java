package com.atelie.ecommerce.application.service.marketing;

import java.math.BigDecimal;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.catalog.event.ProductSavedEvent;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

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
			ProductVariantEntity mainVariant = product.getMainVariant();
			if (mainVariant == null) {
				return;
			}

			BigDecimal currentPrice = mainVariant.getPrice() != null ? mainVariant.getPrice() : BigDecimal.ZERO;
			BigDecimal lastNotifiedPrice = mainVariant.getLastNotifiedPrice();

			if (lastNotifiedPrice == null) {
				mainVariant.setLastNotifiedPrice(currentPrice);
				productRepository.save(product);
				return;
			}

			if (priceChangedDueToMainVariantSwap(product, lastNotifiedPrice)) {
				log.debug("Mudança de variante principal detectada para o produto. Atualizando referência de preço para {}.",
						currentPrice);
				mainVariant.setLastNotifiedPrice(currentPrice);
				productRepository.save(product);
				return;
			}

			if (currentPrice.compareTo(lastNotifiedPrice) < 0) {
				log.info("Queda de preço detectada para o produto: {} -> {}. Iniciando notificações.",
						lastNotifiedPrice, currentPrice);

				notificationService.notifyPriceDrop(product);

				mainVariant.setLastNotifiedPrice(currentPrice);
				productRepository.save(product);
			} else if (currentPrice.compareTo(lastNotifiedPrice) > 0) {
				mainVariant.setLastNotifiedPrice(currentPrice);
				productRepository.save(product);
			}
		});
	}

	/**
	 * Verifica se a mudança no preço do produto foi causada apenas pela troca da
	 * variante principal. Compara o preço de CADA variante com seu valor anterior
	 * para detectar mudança real de preço.
	 */
	private boolean priceChangedDueToMainVariantSwap(ProductEntity product, BigDecimal lastNotifiedPrice) {
		if (product.getVariants() == null || product.getVariants().isEmpty()) {
			return false;
		}

		// Encontra a variante principal atual
		ProductVariantEntity currentMainVariant = product.getVariants().stream()
				.filter(variant -> variant.getIsMain() != null && variant.getIsMain()).findFirst().orElse(null);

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
