package com.atelie.ecommerce.api.shipping.controller;

import java.math.BigDecimal;
import java.util.List;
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
import com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO;
import com.atelie.ecommerce.domain.shipping.model.ShippingQuoteVO;

@RestController
@RequestMapping("/api/shipping")
public class ShippingController {

	private static final Logger log = LoggerFactory.getLogger(ShippingController.class);

	private final ShippingService shippingService;

	public ShippingController(ShippingService shippingService) {
		this.shippingService = shippingService;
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
		log.info("Cálculo de frete concluído em {}ms", (System.currentTimeMillis() - startTime));

		return ResponseEntity.ok(response);
	}

	private ShippingQuoteResponse toResponse(ShippingQuoteVO quote) {
		return ShippingQuoteResponse.builder().provider(quote.provider()).eligible(quote.eligible())
				.freeShippingApplied(quote.freeShippingApplied()).shippingCost(quote.shippingCost())
				.freeShippingThreshold(quote.freeShippingThreshold())
				.options(quote.options().stream().map(option -> toOptionResponse(option)).collect(Collectors.toList()))
				.build();
	}

	private ShippingOptionResponse toOptionResponse(ShippingOptionVO optionValue) {
		return ShippingOptionResponse.builder().identifier(optionValue.id()).title(optionValue.name()).price(optionValue.price())
				.deliveryTime(optionValue.deliveryTime()).freeShipping(optionValue.freeShipping()).providerCode(optionValue.providerCode())
				.build();
	}
}
