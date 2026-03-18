package com.atelie.ecommerce.infrastructure.service.shipping;

import com.atelie.ecommerce.api.config.DynamicConfigService;
import com.atelie.ecommerce.api.serviceengine.ServiceDriver;
import com.atelie.ecommerce.api.serviceengine.util.DriverConfigReader;
import com.atelie.ecommerce.application.service.shipping.J3FlexCepService;
import com.atelie.ecommerce.application.service.shipping.MelhorEnvioAuthService;
import com.atelie.ecommerce.domain.provider.RouteContext;
import com.atelie.ecommerce.domain.provider.RuleMatcher;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.domain.shipping.model.ShippingProvider;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.shipping.JpaShippingProviderRepository;
import com.atelie.ecommerce.infrastructure.persistence.shipping.entity.ShippingProviderEntity;
import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class MelhorEnvioDriver implements ServiceDriver {

    private static final Logger log = LoggerFactory.getLogger(MelhorEnvioDriver.class);

    private final MelhorEnvioClient melhorEnvioClient;
    private final DynamicConfigService dynamicConfigService;
    private final J3FlexCepService j3FlexCepService;
    private final MelhorEnvioAuthService authService;
    private final JpaProductRepository productRepository;
    private final JpaShippingProviderRepository shippingProviderRepository;
    private final RuleMatcher ruleMatcher;

    public MelhorEnvioDriver(MelhorEnvioClient melhorEnvioClient,
                             DynamicConfigService dynamicConfigService,
                             J3FlexCepService j3FlexCepService,
                             MelhorEnvioAuthService authService,
                             JpaProductRepository productRepository,
                             JpaShippingProviderRepository shippingProviderRepository,
                             RuleMatcher ruleMatcher) {
        this.melhorEnvioClient = melhorEnvioClient;
        this.dynamicConfigService = dynamicConfigService;
        this.j3FlexCepService = j3FlexCepService;
        this.authService = authService;
        this.productRepository = productRepository;
        this.shippingProviderRepository = shippingProviderRepository;
        this.ruleMatcher = ruleMatcher;
    }

    @Override
    public String driverKey() {
        return "shipping.melhorenvio";
    }

    @Override
    public ServiceType serviceType() {
        return ServiceType.SHIPPING;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> request, Map<String, Object> config) {
        String action = (String) request.getOrDefault("action", "CALCULATE");

        if ("REVERSE".equals(action)) {
            return executeCreateReverseLabel(request, config);
        }
        if ("CREATE_SHIPMENT".equals(action)) {
            return executeCreateShipment(request, config);
        }

        return executeCalculate(request, config);
    }

    private Map<String, Object> executeCreateShipment(Map<String, Object> request, Map<String, Object> config) {
        try {
            String providerName = "Melhor Envio";
            String token = authService.getValidToken(providerName);
            String baseUrl = authService.getBaseUrl(providerName);

            Map<String, Object> seller = (Map<String, Object>) config.get("seller");
            Map<String, Object> customer = (Map<String, Object>) request.get("customer");
            List<Map<String, Object>> items = (List<Map<String, Object>>) request.get("items");
            Integer serviceId = (Integer) request.get("serviceId");

            if (seller == null || customer == null || items == null || serviceId == null) {
                return error("Dados insuficientes para criar envio (seller, customer, items ou serviceId ausentes)");
            }

            Map<String, Object> payload = new HashMap<>();
            payload.put("service", serviceId);

            // Remetente (Ateliê/Seller)
            payload.put("from", Map.of(
                    "name", seller.get("name"),
                    "email", seller.get("email"),
                    "phone", seller.get("phone"),
                    "document", seller.get("document"),
                    "address", seller.get("address"),
                    "number", seller.get("number"),
                    "district", seller.get("district"),
                    "city", seller.get("city"),
                    "state_abbr", seller.get("state"),
                    "postal_code", seller.get("cep")
            ));

            // Destinatário (Cliente)
            payload.put("to", Map.of(
                    "name", customer.get("name"),
                    "email", customer.get("email"),
                    "phone", customer.get("phone"),
                    "document", customer.get("document"),
                    "address", customer.get("address"),
                    "number", customer.get("number"),
                    "district", customer.get("district"),
                    "city", customer.get("city"),
                    "state_abbr", customer.get("state"),
                    "postal_code", customer.get("cep")
            ));

            payload.put("products", items.stream().map(i -> {
                Map<String, Object> p = new HashMap<>(i);
                p.put("unitary_value", toBigDecimal(i.get("price")));
                return p;
            }).collect(Collectors.toList()));

            payload.put("volumes", request.get("volumes")); // Lista de volumes calculada previamente
            payload.put("options", Map.of("receipt", false, "own_hand", false));

            // 1. Adicionar ao carrinho
            Map<String, Object> cartResponse = melhorEnvioClient.addToCart(baseUrl, token, payload);
            String labelId = (String) cartResponse.get("id");

            if (labelId == null) {
                return error("Falha ao adicionar etiqueta ao carrinho Melhor Envio");
            }

            return Map.of("shipment_id", labelId, "status", "created");

        } catch (Exception e) {
            return error("Erro ao criar envio: " + e.getMessage());
        }
    }

    private Map<String, Object> executeCreateReverseLabel(Map<String, Object> request, Map<String, Object> config) {
        try {
            String providerName = "Melhor Envio";
            String token = authService.getValidToken(providerName);
            String baseUrl = authService.getBaseUrl(providerName);

            Map<String, Object> seller = (Map<String, Object>) config.get("seller");
            Map<String, Object> customer = (Map<String, Object>) request.get("customer");
            List<Map<String, Object>> items = (List<Map<String, Object>>) request.get("items");
            Integer serviceId = (Integer) request.get("serviceId"); // Ex: 1 (PAC), 2 (SEDEX)

            if (seller == null || customer == null || items == null || serviceId == null) {
                return error("Dados insuficientes para gerar logística reversa (seller, customer, items ou serviceId ausentes)");
            }

            // Para Logística Reversa:
            // FROM = Customer (Remetente original virou destinatário, mas na reversa ele é o remetente)
            // TO = Seller (Ateliê)
            Map<String, Object> payload = new HashMap<>();
            payload.put("service", serviceId);
            payload.put("agency", request.get("agency")); // Opcional para algumas transportadoras

            // Remetente (Cliente)
            payload.put("from", Map.of(
                    "name", customer.get("name"),
                    "email", customer.get("email"),
                    "phone", customer.get("phone"),
                    "document", customer.get("document"),
                    "address", customer.get("address"),
                    "number", customer.get("number"),
                    "district", customer.get("district"),
                    "city", customer.get("city"),
                    "state_abbr", customer.get("state"),
                    "postal_code", customer.get("cep")
            ));

            // Destinatário (Vendedor/Ateliê)
            payload.put("to", Map.of(
                    "name", seller.get("name"),
                    "email", seller.get("email"),
                    "phone", seller.get("phone"),
                    "document", seller.get("document"),
                    "address", seller.get("address"),
                    "number", seller.get("number"),
                    "district", seller.get("district"),
                    "city", seller.get("city"),
                    "state_abbr", seller.get("state"),
                    "postal_code", seller.get("cep")
            ));

            payload.put("products", items);
            payload.put("volumes", request.get("volumes")); // Lista de volumes com weight, height, etc.
            payload.put("options", Map.of("receipt", false, "own_hand", false, "reverse", true));

            // 1. Adicionar ao carrinho
            Map<String, Object> cartResponse = melhorEnvioClient.addToCart(baseUrl, token, payload);
            String labelId = (String) cartResponse.get("id");

            if (labelId == null) {
                return error("Falha ao adicionar etiqueta ao carrinho Melhor Envio");
            }

            // 2. Checkout (Pagamento/Confirmação)
            Map<String, Object> checkoutPayload = Map.of("orders", List.of(labelId));
            melhorEnvioClient.checkout(baseUrl, token, checkoutPayload);

            // 3. Resultado
            return Map.of("label_id", labelId, "status", "pending");

        } catch (Exception e) {
            return error("Erro ao gerar logística reversa: " + e.getMessage());
        }
    }

    private Map<String, Object> executeCalculate(Map<String, Object> request, Map<String, Object> config) {
        try {
            String providerName = "Melhor Envio";
            String token = authService.getValidToken(providerName);
            String baseUrl = authService.getBaseUrl(providerName);

            String originZipCode = DriverConfigReader.requireString(config, "zipCode");
            List<String> allowedCarriers = (List<String>) config.getOrDefault("allowedCarriers",
                    Collections.emptyList());

            String destinationZipCode = (String) request.get("cep");
            List<Map<String, Object>> items = (List<Map<String, Object>>) request.getOrDefault("items",
                    Collections.emptyList());

            if (items.isEmpty())
                return error("Carrinho vazio");

            // 1. Cálculo de Cubagem (Caixa Única)
            BigDecimal totalWeight = BigDecimal.ZERO;
            BigDecimal totalVolume = BigDecimal.ZERO;

            List rawItems = (List) items;
            for (Object itemObj : rawItems) {
                UUID productId = null;
                int quantity = 1;

                if (itemObj instanceof Map) {
                    Map itemMap = (Map) itemObj;
                    Object pid = itemMap.get("productId");
                    productId = (pid instanceof UUID) ? (UUID) pid : UUID.fromString(pid.toString());
                    Object qVal = itemMap.get("quantity");
                    quantity = (qVal instanceof Number) ? ((Number) qVal).intValue() : 1;
                } else {
                    try {
                        productId = (UUID) itemObj.getClass().getMethod("getProductId").invoke(itemObj);
                        Object q = itemObj.getClass().getMethod("getQuantity").invoke(itemObj);
                        quantity = (q instanceof Number n) ? n.intValue() : 1;
                    } catch (Exception e) {}
                }

                if (productId != null) {
                    ProductEntity product = productRepository.findById(productId).orElse(null);
                    if (product != null) {
                        BigDecimal weight = product.getWeight() != null ? product.getWeight() : BigDecimal.ZERO;
                        BigDecimal h = product.getHeight() != null ? product.getHeight() : BigDecimal.ONE;
                        BigDecimal w = product.getWidth() != null ? product.getWidth() : BigDecimal.ONE;
                        BigDecimal l = product.getLength() != null ? product.getLength() : BigDecimal.ONE;

                        totalWeight = totalWeight.add(weight.multiply(new BigDecimal(quantity)));
                        BigDecimal vol = h.multiply(w).multiply(l).multiply(new BigDecimal(quantity));
                        totalVolume = totalVolume.add(vol);
                    }
                }
            }

            // Heurística de caixa única baseada no volume total (Raiz cúbica para dimensões
            // equilibradas)
            double side = Math.pow(totalVolume.doubleValue(), 1.0 / 3.0);
            BigDecimal dimension = new BigDecimal(Math.max(side, 1.0)).setScale(2, BigDecimal.ROUND_HALF_UP);

            Map<String, Object> packagePayload = new HashMap<>();
            packagePayload.put("weight", totalWeight);
            packagePayload.put("width", dimension);
            packagePayload.put("height", dimension);
            packagePayload.put("length", dimension);

            Map<String, Object> apiRequest = new HashMap<>();
            apiRequest.put("from", Map.of("postal_code", originZipCode));
            apiRequest.put("to", Map.of("postal_code", destinationZipCode));
            apiRequest.put("package", packagePayload);

            // 2. Chamada à API
            String providerName = "Melhor Envio";
            String token = authService.getValidToken(providerName);
            String baseUrl = authService.getBaseUrl(providerName);
            
            List<Map<String, Object>> responses = melhorEnvioClient.calculate(baseUrl, token, apiRequest);

            // 3. Filtragem e Aplicação de Regras (Frete Grátis via SpEL)
            BigDecimal subtotal = DriverConfigReader.requireMoney(request.get("subtotal"), "subtotal");
            Optional<ShippingProvider> providerOpt = shippingProviderRepository.findByName("Melhor Envio")
                    .map(this::toDomain);

            List<Map<String, Object>> filtered = responses.stream()
                    .filter(r -> r.get("error") == null)
                    .filter(r -> r.get("price") != null)
                    .filter(r -> allowedCarriers.isEmpty() || allowedCarriers.contains(r.get("name").toString()))
                    .map(r -> {
                        Map<String, Object> opt = new HashMap<>();
                        String name = r.get("name").toString();
                        BigDecimal originalPrice = toBigDecimal(r.get("price"));

                        boolean isFree = false;
                        if (providerOpt.isPresent()) {
                            ShippingProvider sp = providerOpt.get();
                            if (sp.getRules() != null && !sp.getRules().isEmpty()) {
                                RouteContext routeCtx = new RouteContext("BR", destinationZipCode, subtotal, request);
                                // Se bater em qualquer regra SpEL configurada visualmente, dá frete grátis
                                isFree = sp.getRules().values().stream()
                                        .map(Object::toString)
                                        .anyMatch(spel -> ruleMatcher.matches(routeCtx, spel).matched());
                            }
                        }

                        opt.put("name", name);
                        opt.put("price", isFree ? BigDecimal.ZERO : originalPrice);
                        opt.put("original_price", originalPrice);
                        opt.put("delivery_time", r.get("delivery_time"));
                        opt.put("free_shipping", isFree);
                        return opt;
                    })
                    .collect(Collectors.toList());

            if (filtered.isEmpty())
                return error("Nenhuma transportadora disponível");

            // Retornamos a primeira opção (ou poderíamos modificar o core para retornar
            // lista)
            // Para manter compatibilidade com ShippingQuoteResponse atual:
            Map<String, Object> best = filtered.get(0);
            Map<String, Object> result = new HashMap<>();
            result.put("provider", best.get("name"));
            result.put("cost", best.get("price"));
            result.put("eligible", true);
            result.put("free_shipping", false); // Regras SpEL serão aplicadas no orquestrador/serviço
            result.put("options", filtered); // Passamos a lista completa para o frontend caso ele suporte

            return result;

        } catch (Exception e) {
            log.error("[DEBUG] Erro no cálculo de frete Melhor Envio: {}", e.getMessage(), e);
            return error(e.getMessage());
        }
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null)
            return BigDecimal.ZERO;
        if (val instanceof BigDecimal)
            return (BigDecimal) val;
        try {
            return new BigDecimal(val.toString());
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    private ShippingProvider toDomain(ShippingProviderEntity entity) {
        if (entity == null) return null;
        return ShippingProvider.builder()
                .id(entity.getId())
                .name(entity.getName())
                .enabled(entity.getEnabled() != null && entity.getEnabled())
                .config(entity.getConfig())
                .rules(entity.getRules())
                .headers(entity.getHeaders())
                .build();
    }

    private Map<String, Object> error(String msg) {
        return Map.of("error", true, "error_message", msg);
    }
}
