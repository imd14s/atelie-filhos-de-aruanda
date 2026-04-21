package com.atelie.ecommerce.api.shipping.controller;
import com.atelie.ecommerce.application.dto.shipping.ShippingOptionResponse;
import com.atelie.ecommerce.application.dto.shipping.ShippingQuoteRequest;
import com.atelie.ecommerce.application.dto.shipping.ShippingQuoteResponse;
import com.atelie.ecommerce.application.service.shipping.ShippingService;
import com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO;
import com.atelie.ecommerce.domain.shipping.model.ShippingQuoteVO;
import jakarta.validation.Valid;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;





@RestController
@RequestMapping("/api/shipping")
public class ShippingController {

    private static final Logger log = LoggerFactory.getLogger(ShippingController.class);

    private final ShippingService shippingService;

    public ShippingController(ShippingService shippingService) {
        this.shippingService = shippingService;
    }

    @PostMapping("/quotes")
    public ResponseEntity<ShippingQuoteResponse> quote(@Valid @RequestBody ShippingQuoteRequest req) {
        log.info("[DEBUG] Requisição de frete iniciada - CEP: {}, Subtotal: {}, Itens: {}, Provider Forçado: {}", 
                req.getCep(), req.getSubtotal(), (req.getItems() != null ? req.getItems().size() : 0), req.getProvider());
        
        long startTime = System.currentTimeMillis();
        ShippingQuoteVO vo = shippingService.quote(req.getCep(), req.getSubtotal(), req.getProvider(),
                req.getItems() != null ? (List<Object>) (List<?>) req.getItems() : null);
        
        ShippingQuoteResponse response = toResponse(vo);
        
        long duration = System.currentTimeMillis() - startTime;
        log.info("[DEBUG] Cálculo de frete concluído em {}ms. Provedor Principal: {}, Preço: {}, Opções Disponíveis: {}", 
                duration, response.getProvider(), response.getShippingCost(), 
                (response.getOptions() != null ? response.getOptions().size() : 0));
        
        return ResponseEntity.ok(response);
    }

    private ShippingQuoteResponse toResponse(ShippingQuoteVO vo) {
        if (vo == null) return null;
        
        List<ShippingOptionResponse> options = vo.options() != null 
                ? vo.options().stream()
                    .map(this::toOptionResponse)
                    .collect(Collectors.toList())
                : null;
        
        return ShippingQuoteResponse.builder()
                .provider(vo.provider())
                .eligible(vo.eligible())
                .freeShippingApplied(vo.freeShippingApplied())
                .shippingCost(vo.shippingCost())
                .freeShippingThreshold(vo.freeShippingThreshold())
                .options(options)
                .build();
    }

    private ShippingOptionResponse toOptionResponse(ShippingOptionVO vo) {
        return ShippingOptionResponse.builder()
                .id(vo.id())
                .name(vo.name())
                .price(vo.price())
                .deliveryTime(vo.deliveryTime())
                .freeShipping(vo.freeShipping())
                .providerCode(vo.providerCode())
                .build();
    }
}
