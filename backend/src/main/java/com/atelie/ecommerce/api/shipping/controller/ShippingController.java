package com.atelie.ecommerce.api.shipping.controller;

import com.atelie.ecommerce.api.config.DynamicConfigService;
import com.atelie.ecommerce.api.shipping.dto.ShippingQuoteRequest;
import com.atelie.ecommerce.api.shipping.dto.ShippingQuoteResponse;
import com.atelie.ecommerce.application.service.shipping.ShippingService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/shipping")
public class ShippingController {

    private static final Logger log = LoggerFactory.getLogger(ShippingController.class);

    private final ShippingService shippingService;
    private final DynamicConfigService dynamicConfigService;

    public ShippingController(ShippingService shippingService, DynamicConfigService dynamicConfigService) {
        this.shippingService = shippingService;
        this.dynamicConfigService = dynamicConfigService;
    }

    @PostMapping("/quote")
    public ResponseEntity<ShippingQuoteResponse> quote(@Valid @RequestBody ShippingQuoteRequest req) {
        log.info("[DEBUG] Requisição de frete iniciada - CEP: {}, Subtotal: {}, Itens: {}, Provider Forçado: {}", 
                req.getCep(), req.getSubtotal(), (req.getItems() != null ? req.getItems().size() : 0), req.getProvider());
        
        long startTime = System.currentTimeMillis();
        try {
            ShippingQuoteResponse response = shippingService.quote(req.getCep(), req.getSubtotal(), req.getProvider(),
                    req.getItems());
            
            long duration = System.currentTimeMillis() - startTime;
            log.info("[DEBUG] Cálculo de frete concluído em {}ms. Provedor Principal: {}, Preço: {}, Opções Disponíveis: {}", 
                    duration, response.getProvider(), response.getShippingCost(), 
                    (response.getOptions() != null ? response.getOptions().size() : 0));
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("[DEBUG] Erro crítico no cálculo de frete: {}", e.getMessage(), e);
            throw e;
        }
    }

    @PostMapping("/configs/refresh")
    public ResponseEntity<Void> refreshConfigs() {
        dynamicConfigService.refresh();
        return ResponseEntity.noContent().build();
    }
}
