package com.atelie.ecommerce.api.shipping.controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.atelie.ecommerce.application.dto.shipping.ShippingOptionResponse;
import com.atelie.ecommerce.application.dto.shipping.ShippingQuoteRequest;
import com.atelie.ecommerce.application.dto.shipping.ShippingQuoteResponse;
import com.atelie.ecommerce.application.service.shipping.ShippingService;
import com.atelie.ecommerce.domain.shipping.gateway.ShippingQuoteCache;
import com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO;
import com.atelie.ecommerce.domain.shipping.model.ShippingQuoteVO;

@RestController
@RequestMapping("/api/shipping")
public class ShippingController {

	private static final Logger log = LoggerFactory.getLogger(ShippingController.class);

	private final ShippingService shippingService;
	private final ShippingQuoteCache shippingQuoteCache;

	public ShippingController(ShippingService shippingService, ShippingQuoteCache shippingQuoteCache) {
		this.shippingService = shippingService;
		this.shippingQuoteCache = shippingQuoteCache;
	}

	@PostMapping("/quotes")
	public ResponseEntity<ShippingQuoteResponse> quote(@Valid @RequestBody ShippingQuoteRequest quoteRequest) {
		String cep = quoteRequest.getCepCode();
		BigDecimal subtotal = quoteRequest.getSubtotal();

		log.info("Calculando frete para CEP: {}, subtotal: {}", cep, subtotal);

		long startTime = System.currentTimeMillis();
		ShippingQuoteVO shippingQuote = shippingService.quote(cep, subtotal, quoteRequest.getProvider(),
				quoteRequest.getItems() != null ? (List<Object>) (List<?>) quoteRequest.getItems() : null);

		ShippingQuoteResponse response = toResponse(shippingQuote);

		String quoteId = null;
		if (shippingQuote.eligible() && shippingQuote.options() != null && !shippingQuote.options().isEmpty()) {
			String itemsHash = buildItemsHash(quoteRequest);
			UUID savedId = shippingQuoteCache.save(cep, itemsHash, shippingQuote.eligible(),
					shippingQuote.shippingCost(), shippingQuote.options());
			if (savedId != null) {
				quoteId = savedId.toString();
				response.setQuoteId(quoteId);
			}
		}

		log.info("Cálculo de frete concluído em {}ms (quoteId: {})", (System.currentTimeMillis() - startTime), quoteId);

		return ResponseEntity.ok(response);
	}

	private String buildItemsHash(ShippingQuoteRequest request) {
		if (request.getItems() == null) return "";
		return request.getItems().stream()
				.map(item -> item.getProductId() + ":" + item.getQuantity())
				.sorted()
				.collect(Collectors.joining("|"));
	}

	private ShippingQuoteResponse toResponse(ShippingQuoteVO quote) {
		return ShippingQuoteResponse.builder().provider(quote.provider()).eligible(quote.eligible())
				.freeShippingApplied(quote.freeShippingApplied()).shippingCost(quote.shippingCost())
				.freeShippingThreshold(quote.freeShippingThreshold())
				.options(quote.options().stream().map(option -> toOptionResponse(option)).collect(Collectors.toList()))
				.build();
	}

	private ShippingOptionResponse toOptionResponse(ShippingOptionVO optionValue) {
		return ShippingOptionResponse.builder().identifier(optionValue.id()).name(optionValue.name()).price(optionValue.price())
				.deliveryTime(optionValue.deliveryTime()).freeShipping(optionValue.freeShipping()).providerCode(optionValue.providerCode())
				.build();
	}
}
