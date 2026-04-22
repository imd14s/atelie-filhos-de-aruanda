package com.atelie.ecommerce.api.shipping.controller;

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
		log.info("[DEBUG] Requisição de frete iniciada - CEP: {}, Subtotal: {}, Itens: {}, Provider Forçado: {}",
				quoteRequest.getCep(), quoteRequest.getSubtotal(), (quoteRequest.getItems() != null ? quoteRequest.getItems().size() : 0),
				quoteRequest.getProvider());

		long startTime = System.currentTimeMillis();
		ShippingQuoteVO shippingQuote = shippingService.quote(quoteRequest.getCep(), quoteRequest.getSubtotal(), quoteRequest.getProvider(),
				quoteRequest.getItems() != null ? (List<Object>) (List<?>) quoteRequest.getItems() : null);

		ShippingQuoteResponse response = toResponse(shippingQuote);

		long duration = System.currentTimeMillis() - startTime;
		log.info(
				"[DEBUG] Cálculo de frete concluído em {}ms. Provedor Principal: {}, Preço: {}, Opções Disponíveis: {}",
				duration, response.getProvider(), response.getShippingCost(),
				(response.getOptions() != null ? response.getOptions().size() : 0));

		return ResponseEntity.ok(response);
	}

	private ShippingQuoteResponse toResponse(ShippingQuoteVO quoteValue) {
		if (quoteValue == null)
			return null;

		List<ShippingOptionResponse> options = quoteValue.options() != null
				? quoteValue.options().stream().map(this::toOptionResponse).collect(Collectors.toList())
				: null;

		return ShippingQuoteResponse.builder().provider(quoteValue.provider()).eligible(quoteValue.eligible())
				.freeShippingApplied(quoteValue.freeShippingApplied()).shippingCost(quoteValue.shippingCost())
				.freeShippingThreshold(quoteValue.freeShippingThreshold()).options(options).build();
	}

	private ShippingOptionResponse toOptionResponse(ShippingOptionVO optionValue) {
		return ShippingOptionResponse.builder().id(optionValue.id()).name(optionValue.name()).price(optionValue.price())
				.deliveryTime(optionValue.deliveryTime()).freeShipping(optionValue.freeShipping()).providerCode(optionValue.providerCode())
				.build();
	}
}
