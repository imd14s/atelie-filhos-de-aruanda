package com.atelie.ecommerce.infrastructure.service.shipping;


import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.application.service.shipping.J3FlexCepService;
import com.atelie.ecommerce.application.service.shipping.MelhorEnvioAuthService;
import com.atelie.ecommerce.domain.provider.RouteContext;
import com.atelie.ecommerce.domain.provider.RuleMatcher;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceDriver;
import com.atelie.ecommerce.infrastructure.serviceengine.util.DriverConfigReader;
import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;
@Component
public class MelhorEnvioDriver implements ServiceDriver {

    private static final Logger log = LoggerFactory.getLogger(MelhorEnvioDriver.class);

    private final MelhorEnvioClient melhorEnvioClient;
    private final DynamicConfigService dynamicConfigService;
    private final J3FlexCepService j3FlexCepService;
    private final MelhorEnvioAuthService authService;
    private final JpaProductRepository productRepository;
    private final RuleMatcher ruleMatcher;

    public MelhorEnvioDriver(MelhorEnvioClient melhorEnvioClient,
                             DynamicConfigService dynamicConfigService,
                             J3FlexCepService j3FlexCepService,
                             MelhorEnvioAuthService authService,
                             JpaProductRepository productRepository,
                             RuleMatcher ruleMatcher) {
        this.melhorEnvioClient = melhorEnvioClient;
        this.dynamicConfigService = dynamicConfigService;
        this.j3FlexCepService = j3FlexCepService;
        this.authService = authService;
        this.productRepository = productRepository;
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
                // Conversão de peso unitário do produto para KG se estiver vindo em Gramas
                BigDecimal wGrams = toBigDecimal(i.get("weight"));
                p.put("weight", wGrams.divide(new BigDecimal("1000.0"), 3, BigDecimal.ROUND_HALF_UP));
                return p;
            }).collect(Collectors.toList()));

            // Ajustar volumes para KG e dimensões mínimas
            List<Map<String, Object>> volumes = (List<Map<String, Object>>) request.get("volumes");
            if (volumes != null) {
                volumes = volumes.stream().map(v -> {
                    Map<String, Object> nv = new HashMap<>(v);
                    BigDecimal weightGrams = toBigDecimal(v.get("weight"));
                    BigDecimal weightKg = weightGrams.divide(new BigDecimal("1000.0"), 3, BigDecimal.ROUND_HALF_UP);
                    if (weightKg.compareTo(new BigDecimal("0.100")) < 0) weightKg = new BigDecimal("0.100");
                    
                    nv.put("weight", weightKg);
                    nv.put("height", Math.max(toBigDecimal(v.get("height")).doubleValue(), 16.0));
                    nv.put("width", Math.max(toBigDecimal(v.get("width")).doubleValue(), 16.0));
                    nv.put("length", Math.max(toBigDecimal(v.get("length")).doubleValue(), 16.0));
                    return nv;
                }).collect(Collectors.toList());
                payload.put("volumes", volumes);
            }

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

            payload.put("products", items.stream().map(i -> {
                Map<String, Object> p = new HashMap<>(i);
                BigDecimal wGrams = toBigDecimal(i.get("weight"));
                p.put("weight", wGrams.divide(new BigDecimal("1000.0"), 3, BigDecimal.ROUND_HALF_UP));
                return p;
            }).collect(Collectors.toList()));

            // Ajustar volumes para Logística Reversa (KG e dimensões mínimas)
            List<Map<String, Object>> volumesRev = (List<Map<String, Object>>) request.get("volumes");
            if (volumesRev != null) {
                volumesRev = volumesRev.stream().map(v -> {
                    Map<String, Object> nv = new HashMap<>(v);
                    BigDecimal weightGrams = toBigDecimal(v.get("weight"));
                    BigDecimal weightKg = weightGrams.divide(new BigDecimal("1000.0"), 3, BigDecimal.ROUND_HALF_UP);
                    if (weightKg.compareTo(new BigDecimal("0.100")) < 0) weightKg = new BigDecimal("0.100");
                    
                    nv.put("weight", weightKg);
                    nv.put("height", Math.max(toBigDecimal(v.get("height")).doubleValue(), 16.0));
                    nv.put("width", Math.max(toBigDecimal(v.get("width")).doubleValue(), 16.0));
                    nv.put("length", Math.max(toBigDecimal(v.get("length")).doubleValue(), 16.0));
                    return nv;
                }).collect(Collectors.toList());
                payload.put("volumes", volumesRev);
            }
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
            log.info("[DEBUG] Melhor Envio - Transportadoras permitidas (config): {}", allowedCarriers);

            String destinationZipCode = (String) request.get("cep");
            List<Map<String, Object>> items = (List<Map<String, Object>>) request.getOrDefault("items",
                    Collections.emptyList());

            if (items.isEmpty())
                return error("Carrinho vazio");

            // 1. Cálculo de Cubagem (Caixa Única)
            BigDecimal totalWeightGrams = BigDecimal.ZERO;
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
                        // Se não houver dimensões cadastradas, adotar fallback para no mínimo formar uma caixa de 16x16x16 futuramente
                        BigDecimal h = product.getHeight() != null && product.getHeight().doubleValue() > 0 ? product.getHeight() : new BigDecimal("16.0");
                        BigDecimal w = product.getWidth() != null && product.getWidth().doubleValue() > 0 ? product.getWidth() : new BigDecimal("16.0");
                        BigDecimal l = product.getLength() != null && product.getLength().doubleValue() > 0 ? product.getLength() : new BigDecimal("16.0");

                        totalWeightGrams = totalWeightGrams.add(weight.multiply(new BigDecimal(quantity)));
                        BigDecimal vol = h.multiply(w).multiply(l).multiply(new BigDecimal(quantity));
                        totalVolume = totalVolume.add(vol);
                        
                        log.info("[DEBUG] Item: {}, Peso (g): {}, Dimensões (cm): {}x{}x{}, Qtd: {}, Volume Acumulado: {}", 
                                product.getName(), weight, h, w, l, quantity, totalVolume);
                    } else {
                        log.warn("[DEBUG] Produto ID {} não encontrado para cálculo de frete.", productId);
                    }
                }
            }

            // Converter peso de Gramas para Quilogramas (Exigência do Melhor Envio)
            BigDecimal totalWeightKg = totalWeightGrams.divide(new BigDecimal("1000.00"), 3, BigDecimal.ROUND_HALF_UP);
            if (totalWeightKg.compareTo(new BigDecimal("0.100")) < 0) {
                totalWeightKg = new BigDecimal("0.100"); // Peso mínimo exigido pelos Correios
            }

            // Heurística de caixa única baseada no volume total (Raiz cúbica para dimensões equilibradas)
            double side = Math.pow(totalVolume.doubleValue(), 1.0 / 3.0);
            
            // Garantir que a aresta da caixa cúbica imaginária não seja inferior a 16cm (Exigência mínima dos Correios)
            BigDecimal dimension = new BigDecimal(Math.max(side, 16.0)).setScale(2, BigDecimal.ROUND_HALF_UP);
            
            log.info("[DEBUG] Cubagem concluída. Peso Total (kg): {}, Lado da Caixa estimado (cm): {}", totalWeightKg, dimension);

            Map<String, Object> packagePayload = new HashMap<>();
            packagePayload.put("weight", totalWeightKg);
            packagePayload.put("width", dimension);
            packagePayload.put("height", dimension);
            packagePayload.put("length", dimension);

            Map<String, Object> apiRequest = new HashMap<>();
            apiRequest.put("from", Map.of("postal_code", originZipCode));
            apiRequest.put("to", Map.of("postal_code", destinationZipCode));
            apiRequest.put("package", packagePayload);
            
            log.info("[DEBUG] Melhor Envio - Payload preparado para API: {}", apiRequest);

            // 2. Chamada à API
            List<Map<String, Object>> responses = melhorEnvioClient.calculate(baseUrl, token, apiRequest);
            log.info("[DEBUG] Melhor Envio - Respostas recebidas ({}): {}", responses.size(), 
                responses.stream().map(r -> r.get("name")).collect(Collectors.toList()));

            // 3. Filtragem e Aplicação de Regras (Frete Grátis via SpEL)
            BigDecimal subtotal = DriverConfigReader.requireMoney(request.get("subtotal"), "subtotal");
            
            // Lendo as regras diretamente do config injetado (via configJson do Painel)
            Map<String, Object> rules = (Map<String, Object>) config.get("rules");

            List<Map<String, Object>> filtered = responses.stream()
                    .filter(r -> r.get("error") == null)
                    .filter(r -> r.get("price") != null)
                    .filter(r -> {
                        if (allowedCarriers.isEmpty()) return true;
                        
                        String carrierName = r.get("name").toString().trim().toLowerCase();
                        String companyName = "";
                        if (r.get("company") instanceof Map) {
                            Map<String, Object> company = (Map<String, Object>) r.get("company");
                            if (company.get("name") != null) {
                                companyName = company.get("name").toString().trim().toLowerCase();
                            }
                        }

                        final String finalCarrier = carrierName;
                        final String finalCompany = companyName;

                        return allowedCarriers.stream().anyMatch(allowed -> {
                            String a = allowed.trim().toLowerCase();
                            // Match exato ou parcial no nome do serviço (ex: ".Package")
                            // ou no nome da empresa (ex: "Jadlog")
                            return finalCarrier.contains(a) || a.contains(finalCarrier) ||
                                   finalCompany.contains(a) || a.contains(finalCompany);
                        });
                    })
                    .map(r -> {
                        Map<String, Object> opt = new HashMap<>();
                        String name = r.get("name").toString();
                        
                        // Prefixar o nome da empresa para melhor legibilidade (ex: "Jadlog .Package")
                        if (r.get("company") instanceof Map) {
                            Map<String, Object> company = (Map<String, Object>) r.get("company");
                            if (company.get("name") != null) {
                                String companyName = company.get("name").toString();
                                if (!name.toLowerCase().contains(companyName.toLowerCase())) {
                                    name = companyName + " " + name;
                                }
                            }
                        }

                        BigDecimal originalPrice = toBigDecimal(r.get("price"));

                        boolean isFree = false;
                        if (rules != null && !rules.isEmpty()) {
                            RouteContext routeCtx = new RouteContext("BR", destinationZipCode, subtotal, request);
                            // Se bater em qualquer regra SpEL configurada visualmente, dá frete grátis
                            isFree = rules.values().stream()
                                    .map(Object::toString)
                                    .anyMatch(spel -> ruleMatcher.matches(routeCtx, spel).matched());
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

    private Map<String, Object> error(String msg) {
        return Map.of("error", true, "error_message", msg);
    }
}
