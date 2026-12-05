package com.atelie.ecommerce.application.service.marketing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.order.model.OrderItem;

/**
 * Simulated data scenarios for the admin e-mail preview and test sends.
 * <p>
 * Every placeholder used by {@link EmailTemplateRenderer#renderBody} has a realistic
 * value. Order scenarios use real active products from the catalog (fixed samples when
 * the catalog is empty) and the same item builders used by real order e-mails.
 */
@Component
public class EmailSampleScenarioCatalog {

    /** Frontend URL used when {@code app.frontend-url} is not configured */
    public static final String DEFAULT_FRONTEND_URL = "https://mundodearuanda.com.br";

    /** Backend URL used to make relative product image paths absolute */
    public static final String DEFAULT_BACKEND_URL = "http://localhost:8080";

    private static final Logger log = LoggerFactory.getLogger(EmailSampleScenarioCatalog.class);
    private static final String SCENARIO_DEFAULT = "default";
    private static final String SCENARIO_LARGE_ORDER = "large_order";
    private static final String SCENARIO_WITH_TRACKING = "with_tracking";
    private static final String SCENARIO_LONG_NAME = "long_name";
    private static final String SCENARIO_MALICIOUS = "malicious";
    private static final int LARGE_ORDER_SIZE = 10;
    private static final String MALICIOUS_TEXT = "<script>alert('xss')</script><a href=\"https://golpe.example\">Clique</a>";

    /**
     * Scenario option shown in the preview selector.
     *
     * @param id    stable identifier sent back by the dashboard
     * @param label human-readable label (pt-BR)
     */
    public record SampleScenario(String id, String label) {}

    private final ProductGateway productGateway;
    private final DynamicConfigService configService;

    /**
     * @param productGateway product lookup (real active products for order items)
     * @param configService  configuration (frontend/backend URLs)
     */
    public EmailSampleScenarioCatalog(final ProductGateway productGateway, final DynamicConfigService configService) {
        this.productGateway = productGateway;
        this.configService = configService;
    }

    /**
     * Lists the scenarios available for an automation type. Order-related types get
     * extra order scenarios (large order, tracking).
     *
     * @param type automation type (null = generic, e.g. campaigns)
     * @return ordered list of scenarios; "default" is always first
     */
    public List<SampleScenario> listScenarios(final AutomationType type) {
        List<SampleScenario> scenarios = new ArrayList<>();
        if (isOrderType(type)) {
            scenarios.add(new SampleScenario(SCENARIO_DEFAULT, "Pedido padrão (2 itens)"));
            scenarios.add(new SampleScenario(SCENARIO_LARGE_ORDER, "Pedido grande (10 itens, cupom e frete)"));
            scenarios.add(new SampleScenario(SCENARIO_WITH_TRACKING, "Pedido com rastreio"));
        } else {
            scenarios.add(new SampleScenario(SCENARIO_DEFAULT, "Padrão"));
        }
        scenarios.add(new SampleScenario(SCENARIO_LONG_NAME, "Nome longo e acentos"));
        scenarios.add(new SampleScenario(SCENARIO_MALICIOUS, "Texto malicioso (teste de segurança)"));
        return scenarios;
    }

    /**
     * Builds the placeholder values for an automation type and scenario.
     *
     * @param type       automation type (null = generic)
     * @param scenarioId scenario id; unknown or null falls back to "default"
     * @return mutable map of placeholder values
     */
    public Map<String, Object> buildContext(final AutomationType type, final String scenarioId) {
        String frontendUrl = configService.get("app.frontend-url", DEFAULT_FRONTEND_URL);
        String scenario = resolveScenario(type, scenarioId);
        Map<String, Object> context = baseValues(frontendUrl);

        boolean largeOrder = SCENARIO_LARGE_ORDER.equals(scenario);
        List<OrderItem> items = sampleItems(largeOrder ? LARGE_ORDER_SIZE : 2);
        applyOrderValues(context, items, largeOrder);
        context.put("order_items", isStaffType(type)
                ? EmailTemplateRenderer.buildStaffItemsTable(items)
                : EmailTemplateRenderer.buildCustomerItemsHtml(items));

        if (!SCENARIO_WITH_TRACKING.equals(scenario) && !largeOrder) {
            context.put("tracking_url", frontendUrl + "/minha-conta/pedidos");
        }
        if (SCENARIO_LONG_NAME.equals(scenario)) {
            String longName = "Maria da Conceição Aparecida dos Santos Gonçalves de Oliveira Brandão";
            context.put("customer_name", longName);
            context.put("name", longName);
            context.put("user_name", longName);
            context.put("author_name", longName);
        }
        if (SCENARIO_MALICIOUS.equals(scenario)) {
            for (String contextKey : List.of("customer_name", "name", "customer_message", "comment_content",
                    "reply_content", "subject", "author_name", "user_name", "reason")) {
                context.put(contextKey, MALICIOUS_TEXT);
            }
        }
        return context;
    }

    /**
     * Returns the scenario id to use, falling back to "default" when unknown for the type.
     */
    private String resolveScenario(final AutomationType type, final String scenarioId) {
        if (scenarioId == null) {
            return SCENARIO_DEFAULT;
        }
        boolean known = listScenarios(type).stream().anyMatch(scenario -> scenario.id().equals(scenarioId));
        return known ? scenarioId : SCENARIO_DEFAULT;
    }

    /**
     * Realistic values for every placeholder used by the default e-mail bodies.
     *
     * @param frontendUrl store base URL for absolute links
     * @return mutable map of base values
     */
    private Map<String, Object> baseValues(final String frontendUrl) {
        Map<String, Object> values = new HashMap<>();
        // Pessoas
        values.put("customer_name", "Maria Silva");
        values.put("name", "Maria Silva");
        values.put("user_name", "Maria Silva");
        values.put("author_name", "João Pereira");
        // Links (sempre absolutos)
        values.put("reset_link", frontendUrl + "/redefinir-senha?token=exemplo");
        values.put("checkout_link", frontendUrl + "/checkout");
        values.put("product_link", frontendUrl + "/produto/vela-sete-linhas");
        values.put("product_image", frontendUrl + "/images/default.png");
        values.put("code", "482913");
        // Pedido
        values.put("order_id", "AFA-20261205-0042");
        values.put("reason", "Pagamento não identificado dentro do prazo.");
        values.put("status_message", "Seu pedido está sendo preparado com carinho.");
        values.put("coupon_code", "AXE10");
        // Contato / CRM / blog / avaliação
        values.put("subject", "Dúvida sobre prazo de entrega");
        values.put("customer_message", "Olá! Gostaria de saber o prazo para entrega em Salvador.");
        values.put("reply_content", "Olá, Maria! O prazo para Salvador é de 5 a 8 dias úteis.");
        values.put("article_title", "Os significados das cores das velas");
        values.put("comment_content", "Que artigo lindo, aprendi muito!");
        values.put("rating", "5");
        // Produto / preço
        values.put("product_name", "Vela Sete Linhas");
        values.put("product_sku", "VEL-7L-001");
        values.put("old_price", "R$ 59,90");
        values.put("new_price", "R$ 44,90");
        values.put("discount_percentage", "25");
        values.put("variant_id", "7f3c2a10-0000-4000-8000-000000000001");
        values.put("current_stock", "-2");
        values.put("requested_qty", "3");
        values.put("threshold", "5");
        // Alertas técnicos da equipe
        values.put("provider", "Mercado Pago");
        values.put("expected_amount", "R$ 149,90");
        values.put("received_amount", "R$ 139,90");
        values.put("data_id", "123456789");
        values.put("client_ip", "203.0.113.10");
        values.put("endpoint", "/api/payments/webhook");
        values.put("attempts", "12");
        values.put("method", "DELETE");
        values.put("resource", "/api/admin/users");
        values.put("component", "PostgreSQL");
        values.put("last_error", "Connection refused");
        values.put("recipient_masked", "m***@gmail.com");
        values.put("account_masked", "m***@gmail.com");
        values.put("job_name", "AbandonedCartScheduler");
        values.put("subscription_id", "SUB-0042");
        values.put("user_id", "USR-0042");
        values.put("source_app", "store");
        values.put("target_app", "dashboard");
        values.put("cep", "40000-000");
        return values;
    }

    /**
     * Fills financial and shipping values mirroring OrderService#buildOrderEmailContext.
     *
     * @param context    map to fill
     * @param items      order items used for the subtotal
     * @param largeOrder whether coupon and paid shipping apply
     */
    private void applyOrderValues(final Map<String, Object> context, final List<OrderItem> items,
            final boolean largeOrder) {
        BigDecimal subtotal = items.stream()
                .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal shipping = new BigDecimal("24.90");
        BigDecimal discount = largeOrder ? subtotal.multiply(new BigDecimal("0.10")).setScale(2, java.math.RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        context.put("subtotal_amount", EmailTemplateRenderer.formatCurrency(subtotal));
        context.put("total_amount", EmailTemplateRenderer.formatCurrency(subtotal.add(shipping).subtract(discount)));
        context.put("shipping_amount", EmailTemplateRenderer.formatCurrency(shipping));
        context.put("shipping_service_detail", " (PAC)");
        context.put("discount_amount", EmailTemplateRenderer.formatCurrency(discount));
        context.put("payment_method_label", largeOrder ? "Cartão de Crédito em 3x" : "Pix");
        context.put("shipping_provider_detail", "Melhor Envio — PAC");
        context.put("estimated_delivery",
                LocalDate.now().plusDays(7).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        context.put("tracking_url", "https://www.melhorrastreio.com.br/rastreio/AA123456789BR");
    }

    /**
     * Builds order items from real active products; falls back to fixed samples.
     *
     * @param count number of items
     * @return order items
     */
    private List<OrderItem> sampleItems(final int count) {
        List<Product> products = List.of();
        try {
            products = productGateway.findByActiveTrue(PageRequest.of(0, count)).getContent();
        } catch (RuntimeException exception) {
            log.warn("Could not load products for e-mail preview: {}", exception.getMessage());
        }

        List<OrderItem> items = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            if (index < products.size() && products.get(index).getPrice() != null) {
                Product product = products.get(index);
                items.add(OrderItem.builder()
                        .productTitle(product.getTitle())
                        .productImage(absoluteImageUrl(product.getImageUrl()))
                        .price(product.getPrice())
                        .quantity(index % 3 == 0 ? 2 : 1)
                        .build());
            } else {
                items.add(fallbackItem(index));
            }
        }
        return items;
    }

    /**
     * Fixed sample item used when the catalog has fewer products than needed.
     */
    private OrderItem fallbackItem(final int index) {
        String frontendUrl = configService.get("app.frontend-url", DEFAULT_FRONTEND_URL);
        return OrderItem.builder()
                .productTitle("Produto de exemplo " + (index + 1))
                .productImage(frontendUrl + "/images/default.png")
                .price(new BigDecimal("39.90"))
                .quantity(1)
                .color(index % 2 == 0 ? "Branca" : null)
                .build();
    }

    /**
     * Makes a stored image path absolute (e-mail clients cannot resolve relative URLs).
     *
     * @param imagePath stored path or URL (may be null)
     * @return absolute URL, or empty string
     */
    private String absoluteImageUrl(final String imagePath) {
        if (imagePath == null || imagePath.isBlank()) {
            return "";
        }
        if (imagePath.startsWith("http")) {
            return imagePath;
        }
        String backendUrl = configService.get("BACKEND_URL", DEFAULT_BACKEND_URL);
        return backendUrl + (imagePath.startsWith("/") ? imagePath : "/" + imagePath);
    }

    /** Whether the type is about an order (gets order scenarios). */
    private static boolean isOrderType(final AutomationType type) {
        return type != null && (type.name().contains("ORDER") || type == AutomationType.PAYMENT_REJECTED);
    }

    /** Whether the e-mail goes to the store staff (gets the staff items table). */
    private static boolean isStaffType(final AutomationType type) {
        return type != null && type.name().startsWith("STAFF_");
    }
}
