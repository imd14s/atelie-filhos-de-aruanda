package com.atelie.ecommerce.application.service.marketing;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductFavoriteRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

@Service
public class PriceDropNotificationService {

	private static final Logger log = LoggerFactory.getLogger(PriceDropNotificationService.class);

	private final JpaProductFavoriteRepository favoriteRepository;
	private final EmailCampaignService campaignService;
	private final EmailTemplateService templateService;
	private final DynamicConfigService configService;

	public PriceDropNotificationService(JpaProductFavoriteRepository favoriteRepository,
			EmailCampaignService campaignService, EmailTemplateService templateService,
			DynamicConfigService configService) {
		this.favoriteRepository = favoriteRepository;
		this.campaignService = campaignService;
		this.templateService = templateService;
		this.configService = configService;
	}

	public void notifyPriceDrop(ProductEntity product) {
		com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity mainVariant = product.getMainVariant();
		String title = mainVariant != null ? mainVariant.getTitle() : "Produto";
		String description = mainVariant != null ? mainVariant.getDescription() : null;
		BigDecimal currentPrice = mainVariant != null ? mainVariant.getPrice() : BigDecimal.ZERO;
		BigDecimal oldPrice = mainVariant != null ? mainVariant.getLastNotifiedPrice() : null;

		log.info("Processando baixa de preço para o produto: {} (ID: {})", title, product.getId());

		if (oldPrice == null || oldPrice.compareTo(currentPrice) <= 0) {
			return;
		}

		double discount = ((oldPrice.doubleValue() - currentPrice.doubleValue()) / oldPrice.doubleValue()) * 100;
		String discountPercentage = String.format("%.0f", discount);

		EmailTemplate template = templateService
				.getByAutomationType(com.atelie.ecommerce.domain.marketing.model.AutomationType.PRODUCT_PRICE_DROP);

		String subject = "Baixou o preço! " + title + " com " + discountPercentage + "% OFF";
		String content = "<h1>O preço baixou!</h1>" + "<p>O item que você favoritou, <strong>" + title
				+ "</strong>, agora está saindo por apenas <strong>R$ " + currentPrice + "</strong>!</p>"
				+ "<p>Aproveite agora!</p>";

		String preheader = null;
		if (template != null) {
			subject = template.getSubject() != null ? template.getSubject() : subject;
			content = template.getContent() != null ? template.getContent() : content;
			preheader = template.getPreheader();
		}

		String frontendUrl = configService.requireString("app.frontend-url");
		// The store route is /produto/{variantSlug}, not /produto/{productId}.
		// Without a valid slug, send the customer to the /produtos catalog.
		String productSlug = mainVariant != null ? mainVariant.getSlug() : null;
		String productPath = productSlug == null || productSlug.isBlank() ? "/produtos" : "/produto/" + productSlug;
		Map<String, String> context = new HashMap<>();
		context.put("product_name", title);
		context.put("product_description", description != null ? description : "");
		context.put("old_price", oldPrice.toString());
		context.put("new_price", currentPrice.toString());
		context.put("discount_percentage", discountPercentage);
		context.put("product_image", getImageUrl(product.getMainImage()));
		context.put("product_link", frontendUrl + productPath);
		context.put("customer_name", "Cliente");
		context.put("name", "Cliente");

		for (Map.Entry<String, String> entry : context.entrySet()) {
			String value = entry.getValue() != null ? entry.getValue() : "";
			String bodyValue = CommunicationService.toBodyValue(entry.getKey(), value);
			subject = subject.replace("{{{" + entry.getKey() + "}}}", value);
			subject = subject.replace("{{" + entry.getKey() + "}}", value);
			content = content.replace("{{{" + entry.getKey() + "}}}", bodyValue);
			content = content.replace("{{" + entry.getKey() + "}}", bodyValue);
			if (preheader != null) {
				preheader = preheader.replace("{{{" + entry.getKey() + "}}}", value);
				preheader = preheader.replace("{{" + entry.getKey() + "}}", value);
			}
		}

		log.info("Notificando interessados no produto {}. Audiência: PRODUCT:{}", title, product.getId());

		String audience = "PRODUCT:" + product.getId();
		if (preheader == null || preheader.isBlank()) {
			campaignService.sendManualMessage(subject, content, audience);
		} else {
			campaignService.sendManualMessage(subject, content, preheader, audience);
		}
	}

	private String getImageUrl(String imagePath) {
		if (imagePath == null || imagePath.isEmpty())
			return "";
		if (imagePath.startsWith("http"))
			return imagePath;
		String backendUrl = configService.get("BACKEND_URL", "http://localhost:8080");
		return backendUrl + (imagePath.startsWith("/") ? imagePath : "/" + imagePath);
	}
}
