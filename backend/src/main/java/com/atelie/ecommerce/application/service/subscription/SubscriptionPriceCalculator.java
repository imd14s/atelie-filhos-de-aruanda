package com.atelie.ecommerce.application.service.subscription;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.atelie.ecommerce.application.service.shipping.ShippingService;
import com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO;
import com.atelie.ecommerce.domain.shipping.model.ShippingQuoteVO;
import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;

@Service
public class SubscriptionPriceCalculator {
	private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(SubscriptionPriceCalculator.class);

	private static final BigDecimal WEEKLY_DISCOUNT = new BigDecimal("0.05"); // 5%
	private static final BigDecimal BIWEEKLY_DISCOUNT = new BigDecimal("0.10"); // 10%
	private static final BigDecimal MONTHLY_DISCOUNT = new BigDecimal("0.15"); // 15%

	private final ShippingService shippingService;

	public SubscriptionPriceCalculator(ShippingService shippingService) {
		this.shippingService = shippingService;
	}

	public BigDecimal calculatePrice(SubscriptionPlan plan, String frequency,
			List<SubscriptionPlan.SubscriptionPlanProduct> selectedProducts, BigDecimal shippingCost,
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
		return products.stream().map(product -> {
			BigDecimal price = product.getPrice() != null ? product.getPrice() : BigDecimal.ZERO;
			int quantity = product.getQuantity() != null ? product.getQuantity() : 1;
			return price.multiply(BigDecimal.valueOf(quantity));
		}).reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	private BigDecimal calculateFrequencyDiscount(String frequency, BigDecimal subtotal) {
		BigDecimal discountPercentage = MONTHLY_DISCOUNT;

		if (frequency != null) {
			switch (frequency.toUpperCase()) {
			case "WEEKLY" :
				discountPercentage = WEEKLY_DISCOUNT;
				break;
			case "BIWEEKLY" :
				discountPercentage = BIWEEKLY_DISCOUNT;
				break;
			case "MONTHLY" :
				discountPercentage = MONTHLY_DISCOUNT;
				break;
			default :
				discountPercentage = MONTHLY_DISCOUNT;
			}
		}

		return subtotal.multiply(discountPercentage).setScale(2, RoundingMode.HALF_UP);
	}

	/**
	 * Calculates shipping cost for a subscription by delegating to
	 * ShippingService.quote(). If the shipping service is unavailable or
	 * no CEP is provided, returns BigDecimal.ZERO as fallback.
	 *
	 * @param cepCode         the destination postal code (CEP)
	 * @param productWeight   the total product weight (currently unused by
	 *                        ShippingService, reserved for future use)
	 * @param shippingProvider the shipping provider code (e.g. "MELHOR_ENVIO")
	 * @param shippingService the shipping service name for matching
	 * @return the calculated shipping cost, or BigDecimal.ZERO if unavailable
	 */
	public BigDecimal calculateShippingCost(String cepCode, BigDecimal productWeight, String shippingProvider,
			String shippingServiceName) {

		if (cepCode == null || cepCode.isBlank()) {
			log.warn("[PRICE-CALC] CEP não informado, retornando custo zero");
			return BigDecimal.ZERO;
		}

		log.info("[PRICE-CALC] Calculando frete para CEP: {}, Provider: {}, Service: {}", cepCode, shippingProvider,
				shippingServiceName);

		try {
			ShippingQuoteVO quoteResponse = shippingService.quote(cepCode, BigDecimal.ZERO, shippingProvider,
					new ArrayList<>());

			if (quoteResponse != null && quoteResponse.options() != null && !quoteResponse.options().isEmpty()) {
				if (shippingServiceName != null && !shippingServiceName.isBlank()) {
					return quoteResponse.options().stream()
							.filter(option -> option.id() != null && option.id().equals(shippingServiceName)
									|| option.name() != null && option.name().equalsIgnoreCase(shippingServiceName))
							.map(ShippingOptionVO::price).findFirst()
							.orElse(quoteResponse.shippingCost() != null ? quoteResponse.shippingCost() : BigDecimal.ZERO);
				}
				return quoteResponse.shippingCost() != null ? quoteResponse.shippingCost() : BigDecimal.ZERO;
			}

			if (quoteResponse != null && quoteResponse.shippingCost() != null) {
				return quoteResponse.shippingCost();
			}
		} catch (Exception exception) {
			log.error("[PRICE-CALC] Erro ao calcular frete via ShippingService para CEP: {}. Retornando zero.", cepCode,
					exception);
		}

		return BigDecimal.ZERO;
	}

	public PriceBreakdown getPriceBreakdown(SubscriptionPlan plan, String frequency,
			List<SubscriptionPlan.SubscriptionPlanProduct> selectedProducts, BigDecimal shippingCost,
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

		return PriceBreakdown.builder().basePrice(basePrice).productsPrice(productsPrice).subtotal(subtotal)
				.frequencyDiscount(discount).subtotalWithDiscount(subtotalWithDiscount)
				.shippingCost(shippingCost != null ? shippingCost : BigDecimal.ZERO)
				.finalPrice(finalPrice.setScale(2, RoundingMode.HALF_UP)).frequency(frequency).build();
	}

	public static class PriceBreakdown {
		private BigDecimal basePrice;
		private BigDecimal productsPrice;
		private BigDecimal subtotal;
		private BigDecimal frequencyDiscount;
		private BigDecimal subtotalWithDiscount;
		private BigDecimal shippingCost;
		private BigDecimal finalPrice;
		private String frequency;

		public PriceBreakdown() {
		}

		public PriceBreakdown(BigDecimal basePrice, BigDecimal productsPrice, BigDecimal subtotal,
				BigDecimal frequencyDiscount, BigDecimal subtotalWithDiscount, BigDecimal shippingCost,
				BigDecimal finalPrice, String frequency) {
			this.basePrice = basePrice;
			this.productsPrice = productsPrice;
			this.subtotal = subtotal;
			this.frequencyDiscount = frequencyDiscount;
			this.subtotalWithDiscount = subtotalWithDiscount;
			this.shippingCost = shippingCost;
			this.finalPrice = finalPrice;
			this.frequency = frequency;
		}

		public BigDecimal getBasePrice() {
			return basePrice;
		}

		public void setBasePrice(BigDecimal basePrice) {
			this.basePrice = basePrice;
		}

		public BigDecimal getProductsPrice() {
			return productsPrice;
		}

		public void setProductsPrice(BigDecimal productsPrice) {
			this.productsPrice = productsPrice;
		}

		public BigDecimal getSubtotal() {
			return subtotal;
		}

		public void setSubtotal(BigDecimal subtotal) {
			this.subtotal = subtotal;
		}

		public BigDecimal getFrequencyDiscount() {
			return frequencyDiscount;
		}

		public void setFrequencyDiscount(BigDecimal frequencyDiscount) {
			this.frequencyDiscount = frequencyDiscount;
		}

		public BigDecimal getSubtotalWithDiscount() {
			return subtotalWithDiscount;
		}

		public void setSubtotalWithDiscount(BigDecimal subtotalWithDiscount) {
			this.subtotalWithDiscount = subtotalWithDiscount;
		}

		public BigDecimal getShippingCost() {
			return shippingCost;
		}

		public void setShippingCost(BigDecimal shippingCost) {
			this.shippingCost = shippingCost;
		}

		public BigDecimal getFinalPrice() {
			return finalPrice;
		}

		public void setFinalPrice(BigDecimal finalPrice) {
			this.finalPrice = finalPrice;
		}

		public String getFrequency() {
			return frequency;
		}

		public void setFrequency(String frequency) {
			this.frequency = frequency;
		}

		public static PriceBreakdownBuilder builder() {
			return new PriceBreakdownBuilder();
		}

		public static class PriceBreakdownBuilder {
			private BigDecimal basePrice;
			private BigDecimal productsPrice;
			private BigDecimal subtotal;
			private BigDecimal frequencyDiscount;
			private BigDecimal subtotalWithDiscount;
			private BigDecimal shippingCost;
			private BigDecimal finalPrice;
			private String frequency;

			public PriceBreakdownBuilder basePrice(BigDecimal basePrice) {
				this.basePrice = basePrice;
				return this;
			}

			public PriceBreakdownBuilder productsPrice(BigDecimal productsPrice) {
				this.productsPrice = productsPrice;
				return this;
			}

			public PriceBreakdownBuilder subtotal(BigDecimal subtotal) {
				this.subtotal = subtotal;
				return this;
			}

			public PriceBreakdownBuilder frequencyDiscount(BigDecimal frequencyDiscount) {
				this.frequencyDiscount = frequencyDiscount;
				return this;
			}

			public PriceBreakdownBuilder subtotalWithDiscount(BigDecimal subtotalWithDiscount) {
				this.subtotalWithDiscount = subtotalWithDiscount;
				return this;
			}

			public PriceBreakdownBuilder shippingCost(BigDecimal shippingCost) {
				this.shippingCost = shippingCost;
				return this;
			}

			public PriceBreakdownBuilder finalPrice(BigDecimal finalPrice) {
				this.finalPrice = finalPrice;
				return this;
			}

			public PriceBreakdownBuilder frequency(String frequency) {
				this.frequency = frequency;
				return this;
			}

			public PriceBreakdown build() {
				return new PriceBreakdown(basePrice, productsPrice, subtotal, frequencyDiscount, subtotalWithDiscount,
						shippingCost, finalPrice, frequency);
			}
		}
	}
}
