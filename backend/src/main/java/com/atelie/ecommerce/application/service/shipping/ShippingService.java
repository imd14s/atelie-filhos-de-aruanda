package com.atelie.ecommerce.application.service.shipping;

import com.atelie.ecommerce.infrastructure.serviceengine.ServiceOrchestrator;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceResult;
import com.atelie.ecommerce.api.shipping.dto.ShippingOptionResponse;
import com.atelie.ecommerce.api.shipping.dto.ShippingQuoteResponse;
import com.atelie.ecommerce.domain.service.model.ServiceProvider;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.domain.service.port.ServiceProviderGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ShippingService {

    private static final Logger log = LoggerFactory.getLogger(ShippingService.class);

    private final ServiceOrchestrator orchestrator;
    private final ServiceProviderGateway providerGateway;

    public ShippingService(ServiceOrchestrator orchestrator, ServiceProviderGateway providerGateway) {
        this.orchestrator = orchestrator;
        this.providerGateway = providerGateway;
    }

    public ShippingQuoteResponse quote(String rawCep, BigDecimal subtotal, String forcedProvider,
            List<com.atelie.ecommerce.api.shipping.dto.ShippingQuoteRequest.ShippingItem> items) {

        String cep = rawCep.replaceAll("\\D", "");
        Map<String, Object> request = new HashMap<>();
        request.put("cep", cep);
        request.put("subtotal", subtotal);
        request.put("items", items);

        if (forcedProvider != null) {
            request.put("forced_provider", forcedProvider);
        }

        List<ServiceProvider> providers = providerGateway.findEnabledByTypeOrdered(ServiceType.SHIPPING);
        log.info("[DEBUG] Provedores de frete habilitados encontrados: {}", 
                providers.stream().map(ServiceProvider::getCode).collect(java.util.stream.Collectors.toList()));
        
        List<ShippingOptionResponse> allOptions = new ArrayList<>();

        String mainProviderName = "Nenhum disponível";
        boolean anyEligible = false;
        BigDecimal bestCost = null;

        for (ServiceProvider p : providers) {
            if (forcedProvider != null && !p.getCode().equals(forcedProvider)) {
                log.info("[DEBUG] Pulando provedor {} (forçado: {})", p.getCode(), forcedProvider);
                continue;
            }

            log.info("[DEBUG] Executando cotação no driver: {}", p.getCode());
            ServiceResult result = orchestrator.executeWithProvider(p, request, "PRODUCTION");

            if (result.success()) {
                Map<String, Object> payload = result.payload();
                boolean eligible = (Boolean) payload.getOrDefault("eligible", false);
                log.info("[DEBUG] Resultado do driver {}: Sucesso. Elegível: {}", p.getCode(), eligible);

                if (eligible) {
                    anyEligible = true;

                    // Se o driver retornar múltiplas opções (ex: Melhor Envio)
                    if (payload.containsKey("options") && payload.get("options") instanceof List) {
                        List<Map<String, Object>> driverOptions = (List<Map<String, Object>>) payload.get("options");
                        log.info("[DEBUG] Driver {} retornou {} opções de frete.", p.getCode(), driverOptions.size());
                        for (Map<String, Object> opt : driverOptions) {
                            allOptions.add(ShippingOptionResponse.builder()
                                    .id(opt.get("id") != null ? opt.get("id").toString() : (String) opt.get("name"))
                                    .name((String) opt.get("name"))
                                    .price(toBigDecimal(opt.get("price")))
                                    .deliveryTime((Integer) opt.get("delivery_time"))
                                    .freeShipping((Boolean) opt.getOrDefault("free_shipping", false))
                                    .providerCode(p.getCode())
                                    .build());
                        }
                    } else {
                        // Opção única (ex: J3 Flex)
                        log.info("[DEBUG] Driver {} retornou opção única: {}", p.getCode(), payload.get("cost"));
                        allOptions.add(ShippingOptionResponse.builder()
                                .id(p.getCode())
                                .name((String) payload.getOrDefault("provider", p.getName()))
                                .price(toBigDecimal(payload.get("cost")))
                                .deliveryTime((Integer) payload.get("delivery_time"))
                                .freeShipping((Boolean) payload.getOrDefault("free_shipping", false))
                                .providerCode(p.getCode())
                                .build());
                    }
                }
            } else {
                log.warn("[DEBUG] FALHA na cotação do driver {}: {}", p.getCode(), result.error());
            }
        }

        if (allOptions.isEmpty() && providers.isEmpty()) {
            return ShippingQuoteResponse.builder()
                    .provider("CONFIG_MISSING")
                    .eligible(false)
                    .freeShippingApplied(false)
                    .shippingCost(BigDecimal.ZERO)
                    .freeShippingThreshold(BigDecimal.ZERO)
                    .build();
        }

        if (!allOptions.isEmpty()) {
            // Ordenar por preço
            allOptions.sort((a, b) -> a.getPrice().compareTo(b.getPrice()));

            ShippingOptionResponse first = allOptions.get(0);
            mainProviderName = first.getName();
            bestCost = first.getPrice();
        }

        return ShippingQuoteResponse.builder()
                .provider(mainProviderName)
                .eligible(anyEligible)
                .freeShippingApplied(false)
                .shippingCost(bestCost)
                .options(allOptions)
                .build();
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null)
            return BigDecimal.ZERO;
        if (val instanceof BigDecimal)
            return (BigDecimal) val;
        if (val instanceof Number)
            return BigDecimal.valueOf(((Number) val).doubleValue());
        try {
            return new BigDecimal(val.toString());
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }
}
