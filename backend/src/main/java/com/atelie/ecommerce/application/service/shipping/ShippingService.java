package com.atelie.ecommerce.application.service.shipping;


import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import com.atelie.ecommerce.domain.service.model.ServiceProvider;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.domain.service.port.ServiceProviderGateway;
import com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO;
import com.atelie.ecommerce.domain.shipping.model.ShippingQuoteVO;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceOrchestrator;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceResult;
@Service
public class ShippingService {

private static final Logger log = LoggerFactory.getLogger(ShippingService.class);

private final ServiceOrchestrator orchestrator;
private final ServiceProviderGateway providerGateway;

public ShippingService(ServiceOrchestrator orchestrator, ServiceProviderGateway providerGateway) {
this.orchestrator = orchestrator;
this.providerGateway = providerGateway;
}

public ShippingQuoteVO quote(String postalCode, BigDecimal subtotal, String forcedProvider,
List<Object> items) {

        String normalizedPostalCode = postalCode.replaceAll("\\D", "");
        Map<String, Object> request = new HashMap<>();
        request.put("cep", normalizedPostalCode);
        request.put("subtotal", subtotal);
        request.put("items", items);

        if (forcedProvider != null) {
            request.put("forced_provider", forcedProvider);
        }

        List<ServiceProvider> providers = providerGateway.findEnabledByTypeOrdered(ServiceType.SHIPPING);
        log.info("[DEBUG] Provedores de frete habilitados encontrados: {}", 
                providers.stream().map(ServiceProvider::getCode).collect(java.util.stream.Collectors.toList()));
        
        List<ShippingOptionVO> allOptions = new ArrayList<>();

        String mainProviderName = "Nenhum disponível";
        boolean anyEligible = false;
        BigDecimal bestCost = null;

        for (ServiceProvider provider : providers) {
            if (forcedProvider != null && !provider.getCode().equals(forcedProvider)) {
                log.info("[DEBUG] Pulando provedor {} (forçado: {})", provider.getCode(), forcedProvider);
                continue;
            }

            log.info("[DEBUG] Executando cotação no driver: {}", provider.getCode());
            ServiceResult result = orchestrator.executeWithProvider(provider, request, "PRODUCTION");

            if (result.success()) {
                Map<String, Object> payload = result.payload();
                boolean eligible = (Boolean) payload.getOrDefault("eligible", false);
                log.info("[DEBUG] Resultado do driver {}: Sucesso. Elegível: {}", provider.getCode(), eligible);

                if (eligible) {
                    anyEligible = true;

                    // Se o driver retornar múltiplas opções (ex: Melhor Envio)
                    if (payload.containsKey("options") && payload.get("options") instanceof List) {
                        List<Map<String, Object>> driverOptions = (List<Map<String, Object>>) payload.get("options");
                        log.info("[DEBUG] Driver {} retornou {} opções de frete.", provider.getCode(), driverOptions.size());
                        for (Map<String, Object> shippingOption : driverOptions) {
                            allOptions.add(new ShippingOptionVO(
                                    shippingOption.get("id") != null ? shippingOption.get("id").toString() : (String) shippingOption.get("name"),
                                    (String) shippingOption.get("name"),
                                    toBigDecimal(shippingOption.get("price")),
                                    (Integer) shippingOption.get("delivery_time"),
                                    (Boolean) shippingOption.getOrDefault("free_shipping", false),
                                    provider.getCode()
                            ));
                        }
                    } else {
                        // Opção única (ex: J3 Flex)
                        log.info("[DEBUG] Driver {} retornou opção única: {}", provider.getCode(), payload.get("cost"));
                        allOptions.add(new ShippingOptionVO(
                                provider.getCode(),
                                (String) payload.getOrDefault("provider", provider.getName()),
                                toBigDecimal(payload.get("cost")),
                                (Integer) payload.get("delivery_time"),
                                (Boolean) payload.getOrDefault("free_shipping", false),
                                provider.getCode()
                        ));
                    }
                }
            } else {
                log.warn("[DEBUG] FALHA na cotação do driver {}: {}", provider.getCode(), result.error());
            }
        }

        if (allOptions.isEmpty() && providers.isEmpty()) {
            return new ShippingQuoteVO(
                    "CONFIG_MISSING",
                    false,
                    false,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    new ArrayList<>()
            );
        }

        if (!allOptions.isEmpty()) {
            // Ordenar por preço
            allOptions.sort((a, b) -> a.price().compareTo(b.price()));

            ShippingOptionVO first = allOptions.get(0);
            mainProviderName = first.name();
            bestCost = first.price();
        }

        return new ShippingQuoteVO(
                mainProviderName,
                anyEligible,
                false,
                bestCost,
                null,
                allOptions
        );
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null)
            return BigDecimal.ZERO;
        if (value instanceof BigDecimal)
            return (BigDecimal) value;
        if (value instanceof Number)
            return BigDecimal.valueOf(((Number) value).doubleValue());
        try {
            return new BigDecimal(value.toString());
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }
}
