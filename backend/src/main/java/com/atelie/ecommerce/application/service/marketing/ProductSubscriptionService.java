package com.atelie.ecommerce.application.service.marketing;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.gateway.ProductSubscriptionGateway;
import com.atelie.ecommerce.domain.marketing.model.ProductSubscription;

@Service
public class ProductSubscriptionService {

	private final ProductSubscriptionGateway subscriptionGateway;
	private final ProductService productService;

	public ProductSubscriptionService(ProductSubscriptionGateway subscriptionGateway, ProductService productService) {
		this.subscriptionGateway = subscriptionGateway;
		this.productService = productService;
	}

	public List<ProductSubscription> getMySubscriptions(UUID userId) {
		return subscriptionGateway.findByUserId(userId);
	}

    public ProductSubscription createSubscription(UUID userId, UUID productId, Integer frequencyDays) {
        Product product = productService.findById(productId);
        if (product == null) {
            throw new NotFoundException("Produto não encontrado");
        }

        // Usar preço da variante principal
        ProductVariant mainVariant = product.getVariants().stream()
                .filter(ProductVariant::getIsMain)
                .findFirst()
                .orElse(product.getVariants().get(0));

        int freq = frequencyDays != null ? frequencyDays : 30;

        ProductSubscription subscription = ProductSubscription.builder().userId(userId).productId(productId)
                .frequencyDays(freq).nextDelivery(LocalDate.now().plusDays(freq)).status("ACTIVE")
                .price(mainVariant.getPrice()).createdAt(LocalDateTime.now()).build();

        return subscriptionGateway.save(subscription);
    }

	public ProductSubscription updateStatus(UUID userId, UUID subscriptionId, String status, boolean isAdmin) {
		ProductSubscription subscription = subscriptionGateway.findById(subscriptionId)
				.orElseThrow(() -> new NotFoundException("Assinatura não encontrada"));

		if (!isAdmin && !userId.equals(subscription.getUserId())) {
			throw new SecurityException("Sem permissão para alterar esta assinatura");
		}

		subscription.setStatus(status);
		subscription.setUpdatedAt(LocalDateTime.now());

		return subscriptionGateway.save(subscription);
	}
}
