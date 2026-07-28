package com.atelie.ecommerce.application.service.marketing;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.auth.gateway.UserGateway;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.marketing.gateway.EmailTemplateGateway;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailSignature;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import com.atelie.ecommerce.domain.order.model.OrderItem;

@Service
@RequiredArgsConstructor
public class EmailTemplateService {

    private final EmailTemplateGateway templateGateway;
    private final com.atelie.ecommerce.domain.media.MediaCleanupRegistrar mediaCleanupRegistrar;
    private final DynamicConfigService configService;
    private final EmailSignatureService signatureService;
    private final ProductGateway productGateway;
    private final UserGateway userGateway;

    public List<EmailTemplate> getAllTemplates() {
        return templateGateway.findAll();
    }

    public Page<EmailTemplate> getAllTemplates(Pageable pageable) {
        return templateGateway.findAll(pageable);
    }

    public EmailTemplate getTemplateById(UUID templateId) {
        return templateGateway.findById(templateId)
                .orElseThrow(() -> new NoSuchElementException("Template não encontrado."));
    }

    public EmailTemplate getByAutomationType(AutomationType type) {
        return templateGateway.findByAutomationTypeAndActiveIsTrue(type).orElse(null);
    }

    @Transactional
    public EmailTemplate saveTemplate(EmailTemplate template) {
        return templateGateway.save(template);
    }

    @Transactional
    public EmailTemplate updateTemplate(UUID templateId, EmailTemplate partialUpdate) {
        EmailTemplate existing = getTemplateById(templateId);

        if (partialUpdate.getName() != null) {
            existing.setName(partialUpdate.getName());
        }
        if (partialUpdate.getSubject() != null) {
            existing.setSubject(partialUpdate.getSubject());
        }
        if (partialUpdate.getContent() != null) {
            existing.setContent(partialUpdate.getContent());
        }
        if (partialUpdate.getAutomationType() != null) {
            existing.setAutomationType(partialUpdate.getAutomationType());
        }
        existing.setSignatureId(partialUpdate.getSignatureId());
        existing.setAutomationDescription(partialUpdate.getAutomationDescription());
        existing.setActive(partialUpdate.isActive());

        return templateGateway.save(existing);
    }

    @Transactional
    public void deleteTemplate(UUID templateId) {
        EmailTemplate template = templateGateway.findById(templateId).orElse(null);
        java.util.Set<String> mediaUrls = template == null
                ? java.util.Collections.emptySet()
                : com.atelie.ecommerce.domain.media.RichTextMediaCollector.collect(template.getContent());

        templateGateway.deleteById(templateId);

        mediaCleanupRegistrar.scheduleCleanup(mediaUrls);
    }

    /**
     * Renders a template with brand card applied for preview purposes.
     * Replaces placeholders with sample values for visual preview.
     * <p>
     * Preview data sources:
     * - Product/variant: first active product from DB
     * - Admin/customer: first admin user from DB
     * - Random codes/tokens: generated to resemble API output
     * - Order data: randomized mock values
     * <p>
     * IMPORTANT: This method is ONLY called from the preview endpoint.
     * Real email sending (sendAutomation) uses real context data, never this method.
     *
     * @param templateId the template UUID
     * @param context optional map of placeholder values to substitute
     * @return complete HTML document with brand card layout
     */
    public String renderPreview(UUID templateId, Map<String, String> context) {
        EmailTemplate template = getTemplateById(templateId);
        String content = template.getContent();

        Map<String, String> previewContext = context != null ? context : getPreviewContext(template.getAutomationType());
        for (Map.Entry<String, String> entry : previewContext.entrySet()) {
            content = content.replace("{{{" + entry.getKey() + "}}}", entry.getValue());
            content = content.replace("{{" + entry.getKey() + "}}}", entry.getValue());
        }

        String frontendUrl = configService.get("app.frontend-url", "https://ateliefilhosdearuanda.com.br");
        String logoUrl = frontendUrl + "/logo.png";
        String unsubscribeLink = frontendUrl + "/unsubscribe";

        String signatureHtml = "";
        if (template.getSignatureId() != null) {
            try {
                EmailSignature signature = signatureService.findById(template.getSignatureId());
                if (signature != null) {
                    signatureHtml = signatureService.generateHtml(signature);
                    if (signature.getLogoUrl() != null && !signature.getLogoUrl().isBlank()) {
                        logoUrl = signature.getLogoUrl();
                    }
                }
            } catch (Exception exception) {
                // signature not found, continue without it
            }
        }

        return EmailTemplateRenderer.renderLayout(content, logoUrl, frontendUrl, unsubscribeLink, signatureHtml);
    }

    /**
     * Returns the default body HTML for a given automation type, with mock
     * placeholders (no real DB data needed). Called from the frontend when
     * the user clicks "CRIAR NOVO" so the editor starts with the correct
     * branded template instead of a generic empty/stale DEFAULT_TEMPLATES.
     */
    public String getDefaultContentForType(AutomationType type) {
        Map<String, String> previewContext = getPreviewContext(type);
        Map<String, Object> bodyContext = new HashMap<>(previewContext);
        String html = EmailTemplateRenderer.renderBody(type, bodyContext);
        for (Map.Entry<String, String> entry : previewContext.entrySet()) {
            String value = entry.getValue();
            html = html.replace("{{{" + entry.getKey() + "}}}", value);
        }
        return html;
    }

    /**
     * Renders a draft template (not yet persisted) with mock context for preview.
     * Substitutes placeholders, optionally resolves a signature, and wraps in the brand layout.
     *
     * @param automationType the AutomationType code
     * @param content        raw HTML with {{{placeholder}}} tokens
     * @param signatureId    optional signature id; when provided, the brand logo and signature
     *                       block are both resolved from the signature record
     */
    public String renderDraft(String automationType, String content, UUID signatureId) {
        AutomationType type = AutomationType.valueOf(automationType);
        Map<String, String> previewContext = getPreviewContext(type);

        String renderedContent = content;
        for (Map.Entry<String, String> entry : previewContext.entrySet()) {
            String value = entry.getValue();
            renderedContent = renderedContent.replace("{{{" + entry.getKey() + "}}}", value);
            renderedContent = renderedContent.replace("{{" + entry.getKey() + "}}}", value);
        }

        String frontendUrl = configService.get("app.frontend-url", "https://ateliefilhosdearuanda.com.br");
        String logoUrl = frontendUrl + "/logo.png";
        String unsubscribeLink = frontendUrl + "/unsubscribe";
        String signatureHtml = "";

        if (signatureId != null) {
            try {
                EmailSignature signature = signatureService.findById(signatureId);
                if (signature != null) {
                    signatureHtml = signatureService.generateHtml(signature);
                    if (signature.getLogoUrl() != null && !signature.getLogoUrl().isBlank()) {
                        logoUrl = signature.getLogoUrl();
                    }
                }
            } catch (Exception exception) {
                // signature not found, fall back to default logo
            }
        }

        return EmailTemplateRenderer.renderLayout(renderedContent, logoUrl, frontendUrl, unsubscribeLink, signatureHtml);
    }

    /**
     * Builds preview context using real DB data (product, admin) and random mock values.
     * Only called from renderPreview - never used in real email sending.
     */
    private Map<String, String> getPreviewContext(AutomationType type) {
        Map<String, String> contextMap = new HashMap<>();

        Product product = fetchFirstActiveProduct();
        User admin = fetchFirstAdminUser();

        String productName = "Vela de Ogum 18cm com Ervas - Força, Defesa e Caminhos Abertos | Kit 3 Unidades para Proteção Espiritual";
        BigDecimal productPrice = BigDecimal.valueOf(25.47);
        String productImageUrl = "/images/default.webp";

        if (product != null) {
            productName = product.getTitle() != null ? product.getTitle() : productName;
            productPrice = product.getPrice() != null ? product.getPrice() : productPrice;
            productImageUrl = product.getImageUrl() != null ? product.getImageUrl() : productImageUrl;
        }

        String customerName = admin != null ? admin.getName() : "Cliente Exemplo";
        String customerEmail = admin != null ? admin.getEmail() : "cliente@exemplo.com";
        String orderId = "PED-" + generateRandomInt(10000, 99999);
        String totalAmount = "R$ " + formatPrice(productPrice);
        String trackingCode = "BR" + generateRandomInt(10000000, 99999999) + "BR";
        String trackingUrl = "https://rastreio.com/" + trackingCode;

        String verificationCode = String.format("%06d", generateRandomInt(100000, 999999));
        String resetToken = UUID.randomUUID().toString();
        String resetLink = "https://ateliefilhosdearuanda.com.br/reset/" + resetToken;
        String affiliateCode = "AF-" + generateRandomInt(10000, 99999);

        List<OrderItem> orderItems = buildMockOrderItems(productName, productPrice, productImageUrl);
        String orderItemsCustomerHtml = EmailTemplateRenderer.buildCustomerItemsHtml(orderItems);
        String orderItemsStaffHtml = EmailTemplateRenderer.buildStaffItemsTable(orderItems);

        return switch (type) {
            case USER_VERIFY -> Map.of(
                    "name", customerName,
                    "code", verificationCode
            );
            case ORDER_CONFIRM, ORDER_PAYMENT_CONFIRMED, ORDER_OUT_FOR_DELIVERY, ORDER_SHIPPED,
                 ORDER_DELIVERED -> {
                contextMap.put("customer_name", customerName);
                contextMap.put("order_id", orderId);
                contextMap.put("product_name", productName);
                contextMap.put("total_amount", totalAmount);
                contextMap.put("subtotal_amount", totalAmount);
                contextMap.put("shipping_amount", "R$ 15,00");
                contextMap.put("shipping_service_detail", " (PAC)");
                contextMap.put("payment_method_label", "Cart\u00e3o de Cr\u00e9dito em 3x");
                contextMap.put("shipping_provider_detail", "Correios \u2014 PAC");
                contextMap.put("estimated_delivery", "15/08/2026");
                contextMap.put("tracking_url", trackingUrl);
                contextMap.put("order_items", orderItemsCustomerHtml);
                yield contextMap;
            }
            case ORDER_CANCELLED -> {
                contextMap.put("customer_name", customerName);
                contextMap.put("order_id", orderId);
                contextMap.put("product_name", productName);
                contextMap.put("total_amount", totalAmount);
                contextMap.put("subtotal_amount", totalAmount);
                contextMap.put("payment_method_label", "Pix");
                contextMap.put("reason", "Cliente solicitou cancelamento");
                contextMap.put("order_items", orderItemsCustomerHtml);
                yield contextMap;
            }
            case PASSWORD_RESET -> Map.of(
                    "name", customerName,
                    "reset_link", resetLink
            );
            case PASSWORD_CHANGE -> Map.of("name", customerName);
            case NEWSLETTER_CONFIRM -> Map.of("name", customerName);
            case AFFILIATE_INVITE -> Map.of(
                    "name", customerName,
                    "reset_link", resetLink,
                    "code", affiliateCode
            );
            case PAYMENT_REJECTED -> {
                contextMap.put("customer_name", customerName);
                contextMap.put("order_id", orderId);
                contextMap.put("status_message", "Cartão recusado pelo emissor");
                contextMap.put("checkout_link", "https://ateliefilhosdearuanda.com.br/checkout");
                contextMap.put("order_items", orderItemsCustomerHtml);
                yield contextMap;
            }
            case CRM_REPLY -> Map.of(
                    "customer_name", customerName,
                    "subject", "Dúvida sobre produto",
                    "customer_message", "Gostaria de saber mais sobre este produto...",
                    "reply_content", "Olá! Ficamos felizes em ajudar. Este produto é artesanal..."
            );
            case BLOG_COMMENT_REPLY -> Map.of(
                    "user_name", customerName,
                    "article_title", "Guia de Decoração Espiritual",
                    "comment_content", "Artigo maravilhoso!",
                    "reply_content", "Obrigada pelo carinho!"
            );
            case PRODUCT_PRICE_DROP -> {
                contextMap.put("customer_name", customerName);
                contextMap.put("product_name", productName);
                contextMap.put("new_price", "R$ " + formatPrice(productPrice.multiply(BigDecimal.valueOf(0.80))));
                contextMap.put("old_price", "R$ " + formatPrice(productPrice));
                contextMap.put("discount_percentage", "20");
                contextMap.put("product_image", productImageUrl);
                contextMap.put("product_link", "https://ateliefilhosdearuanda.com.br/produto/"
                        + generateRandomInt(1000, 9999));
                yield contextMap;
            }
            case STAFF_ORDER_PLACED -> {
                contextMap.put("order_id", orderId);
                contextMap.put("customer_name", customerName);
                contextMap.put("total_amount", totalAmount);
                contextMap.put("order_items", orderItemsStaffHtml);
                yield contextMap;
            }
            case STAFF_ORDER_PAYMENT_CONFIRMED -> Map.of(
                    "order_id", orderId,
                    "customer_name", customerName
            );
            case STAFF_ORDER_SHIPPED -> Map.of(
                    "order_id", orderId,
                    "customer_name", customerName
            );
            case STAFF_ORDER_OUT_FOR_DELIVERY -> Map.of(
                    "order_id", orderId,
                    "customer_name", customerName
            );
            case STAFF_ORDER_DELIVERED -> Map.of(
                    "order_id", orderId,
                    "customer_name", customerName
            );
            case STAFF_ORDER_CANCELLED -> {
                contextMap.put("order_id", orderId);
                contextMap.put("customer_name", customerName);
                contextMap.put("reason", "Cliente solicitou cancelamento");
                contextMap.put("order_items", orderItemsStaffHtml);
                yield contextMap;
            }
            case STAFF_BLOG_COMMENT -> Map.of(
                    "article_title", "Guia de Decoração",
                    "author_name", customerName,
                    "comment_content", "Artigo incrível!"
            );
            case STAFF_PRODUCT_REVIEW -> {
                contextMap.put("product_name", productName);
                contextMap.put("product_image", productImageUrl);
                contextMap.put("product_sku", "SKU-" + generateRandomInt(10000, 99999));
                contextMap.put("customer_name", customerName);
                contextMap.put("rating", "5");
                contextMap.put("comment_content", "Adorei o produto!");
                yield contextMap;
            }
            case ADMIN_NEW_CONTACT -> Map.of(
                    "name", customerName,
                    "email", customerEmail,
                    "subject", "Dúvida sobre entrega",
                    "message", "Gostaria de saber o prazo de entrega..."
            );
            default -> Map.of("name", customerName);
        };
    }

    private Product fetchFirstActiveProduct() {
        try {
            Page<Product> page = productGateway.findByActiveTrue(PageRequest.of(0, 1));
            return page.isEmpty() ? null : page.getContent().getFirst();
        } catch (Exception exception) {
            return null;
        }
    }

    private User fetchFirstAdminUser() {
        try {
            List<User> users = userGateway.findAll();
            return users.stream()
                    .filter(user -> user.getRole() == Role.ADMIN)
                    .findFirst()
                    .orElse(null);
        } catch (Exception exception) {
            return null;
        }
    }

    private List<OrderItem> buildMockOrderItems(String productName, BigDecimal price, String imageUrl) {
        List<OrderItem> items = new ArrayList<>();
        items.add(OrderItem.builder()
                .productId(UUID.randomUUID().toString())
                .variantId(UUID.randomUUID().toString())
                .productTitle(productName)
                .productImage(imageUrl)
                .sku("SKU-" + generateRandomInt(10000, 99999))
                .quantity(1)
                .price(price)
                .color("Branca")
                .size("Médio")
                .build());
        return items;
    }

    private static int generateRandomInt(int minimumValue, int maximumValue) {
        return ThreadLocalRandom.current().nextInt(minimumValue, maximumValue);
    }

    private static String formatPrice(BigDecimal value) {
        if (value == null) {
            return "0,00";
        }
        return String.format("%,.2f", value).replace(",", "X").replace(".", ",").replace("X", ".");
    }
}
