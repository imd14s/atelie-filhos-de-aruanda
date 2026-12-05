package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.order.model.OrderItem;

@DisplayName("DDT: EmailTemplateRenderer — Card Layout & Body Generation")
class EmailTemplateRendererDDTTest {

    private static final String LOGO_URL = "https://ateliefilhosdearuanda.com.br/logo.png";
    private static final String FRONTEND_URL = "https://ateliefilhosdearuanda.com.br";
    private static final String UNSUBSCRIBE_URL = FRONTEND_URL + "/unsubscribe";

    // ---------------------------------------------------------------------------------
    // renderLayout() scenarios
    // ---------------------------------------------------------------------------------

    private record LayoutScenario(
            String description,
            String bodyContent,
            String logoUrl,
            String frontendUrl,
            String unsubscribeUrl,
            String signatureHtml,
            String expectedLevel
    ) {}

    private static Stream<Arguments> provideLayoutScenarios() {
        return Stream.of(
                Arguments.of(new LayoutScenario(
                        "CF01: Layout completo com body, signature e unsubscribe",
                        "<p>Conteúdo principal</p>",
                        LOGO_URL, FRONTEND_URL, UNSUBSCRIBE_URL,
                        "<p>Assinatura</p>",
                        "HIGH")),
                Arguments.of(new LayoutScenario(
                        "CF02: Layout com body vazio e sem signature",
                        "", LOGO_URL, FRONTEND_URL, UNSUBSCRIBE_URL,
                        null,
                        "MEDIUM")),
                Arguments.of(new LayoutScenario(
                        "CF03: Layout com signature nula",
                        "<p>Corpo</p>", LOGO_URL, FRONTEND_URL, UNSUBSCRIBE_URL,
                        "",
                        "MEDIUM")),
                Arguments.of(new LayoutScenario(
                        "CF04: Placeholders no body ainda por substituir",
                        "Olá {{{customer_name}}}, pedido #{{{order_id}}}",
                        LOGO_URL, FRONTEND_URL, UNSUBSCRIBE_URL,
                        null,
                        "HIGH"))
        );
    }

    @ParameterizedTest(name = "{index} — {0}")
    @MethodSource("provideLayoutScenarios")
    @DisplayName("renderLayout — estrutura e identidade visual do card")
    void renderLayout_StructureAndBrand(LayoutScenario scenario) {
        String result = EmailTemplateRenderer.renderLayout(
                scenario.bodyContent(),
                scenario.logoUrl(),
                scenario.frontendUrl(),
                scenario.unsubscribeUrl(),
                scenario.signatureHtml()
        );

        // Estrutura obrigatória do card
        assertAll(
                () -> assertTrue(result.contains("<!DOCTYPE html>"),
                        "Deve conter DOCTYPE HTML"),
                () -> assertTrue(result.contains("<table"),
                        "Deve conter estrutura de tabela para layout de email"),
                () -> assertTrue(result.contains(scenario.logoUrl()),
                        "Deve conter a URL do logo"),
                () -> assertTrue(result.contains(BrandPalette.AZUL_PROFUNDO),
                        "Deve usar azul profundo no header/footer"),
                () -> assertTrue(result.contains(BrandPalette.DOURADO_SUAVE),
                        "Deve usar dourado suave como cor de destaque"),
                () -> assertTrue(result.contains("Ateli\u00ea Filhos de Aruanda"),
                        "Deve conter o nome da marca"),
                // Header improvements
                () -> assertTrue(result.contains("x-apple-disable-message-reformatting"),
                        "Deve conter meta tag Apple Mail"),
                () -> assertTrue(result.contains("fonts.googleapis.com"),
                        "Deve conter link para Google Fonts"),
                () -> assertTrue(result.contains("class=\"email-container\""),
                        "Deve conter classe CSS responsive email-container"),
                () -> assertTrue(result.contains("class=\"email-heading\""),
                        "Deve conter classe CSS email-heading"),
                () -> assertTrue(result.contains("class=\"email-logo\""),
                        "Deve conter classe CSS email-logo"),
                () -> assertTrue(result.contains("Alt=") || result.contains("alt="),
                        "Deve conter alt text na logo"),
                // Style / responsive
                () -> assertTrue(result.contains("@media only screen and (max-width:600px)"),
                        "Deve conter media query para mobile"),
                () -> assertTrue(result.contains("Cancelar inscri\u00e7\u00e3o"),
                        "Deve conter link de cancelamento de inscrição"),
                () -> assertTrue(result.contains(scenario.unsubscribeUrl()),
                        "Deve conter URL de unsubscribe"),
                () -> assertTrue(result.contains(scenario.frontendUrl() + "/privacidade"),
                        "Deve conter link para política de privacidade"),
                () -> assertTrue(containsIgnoreWhitespace(result, scenario.bodyContent()),
                        "Deve conter o conteúdo do body passado"),
                // Footer support section
                () -> assertTrue(result.contains("mundodearuanda@gmail.com"),
                        "Deve conter e-mail de suporte no footer (mundodearuanda@gmail.com)"),
                () -> assertTrue(result.contains("Precisa de ajuda?"),
                        "Deve conter texto de ajuda no footer"),
                // Social media links
                () -> assertTrue(result.contains(BrandPalette.SOCIAL_INSTAGRAM),
                        "Deve conter link do Instagram no footer"),
                () -> assertTrue(result.contains(BrandPalette.SOCIAL_TIKTOK),
                        "Deve conter link do TikTok no footer"),
                () -> assertTrue(result.contains(BrandPalette.SOCIAL_YOUTUBE),
                        "Deve conter link do YouTube no footer"),
                () -> assertTrue(result.contains(BrandPalette.SOCIAL_ML),
                        "Deve conter link do Mercado Livre no footer"),
                () -> assertTrue(result.contains("alt=\"Instagram\""),
                        "Deve conter alt text do Instagram"),
                () -> assertTrue(result.contains("alt=\"TikTok\""),
                        "Deve conter alt text do TikTok"),
                () -> assertTrue(result.contains("alt=\"YouTube\""),
                        "Deve conter alt text do YouTube"),
                () -> assertTrue(result.contains("alt=\"Mercado Livre\""),
                        "Deve conter alt text do Mercado Livre")
        );

        // Quando tem signature, deve estar presente no resultado
        if (scenario.signatureHtml() != null && !scenario.signatureHtml().isEmpty()) {
            assertTrue(containsIgnoreWhitespace(result, scenario.signatureHtml()),
                    "Deve conter a assinatura HTML quando fornecida");
        }
    }

    @Test
    @DisplayName("PH01: renderLayout com preheaderText — deve gerar span invisível")
    void renderLayout_WithPreheader() {
        String preheader = "Confira seu pedido #123 - Recebemos com sucesso!";
        String result = EmailTemplateRenderer.renderLayout(
                "<p>Conte\u00fado</p>", LOGO_URL, FRONTEND_URL, UNSUBSCRIBE_URL, null, preheader);

        assertAll(
                () -> assertTrue(result.contains("display:none"),
                        "Preheader deve estar escondido via display:none"),
                () -> assertTrue(result.contains("mso-hide:all"),
                        "Preheader deve ter mso-hide para Outlook"),
                () -> assertTrue(result.contains(preheader),
                        "Texto do preheader deve estar presente no HTML"),
                () -> assertTrue(result.indexOf("display:none") < result.indexOf("<table"),
                        "Preheader deve vir antes do conteudo visivel")
        );
    }

    @Test
    @DisplayName("PH02: renderLayout com preheaderText null — sem span preheader")
    void renderLayout_NullPreheader() {
        String result = EmailTemplateRenderer.renderLayout(
                "<p>Conte\u00fado</p>", LOGO_URL, FRONTEND_URL, UNSUBSCRIBE_URL, null, null);
        // Should NOT contain the preheader hidden div
        int firstBody = result.indexOf("<body");
        String afterBody = result.substring(firstBody);
        assertFalse(afterBody.startsWith("<div"),
                "Body nao deve comecar com div preheader quando preheader null");
    }

    @Test
    @DisplayName("PH03: renderLayout com preheaderText vazio — sem span preheader")
    void renderLayout_BlankPreheader() {
        String result = EmailTemplateRenderer.renderLayout(
                "<p>Conte\u00fado</p>", LOGO_URL, FRONTEND_URL, UNSUBSCRIBE_URL, null, "");
        assertFalse(result.contains("mso-hide:all"),
                "Nao deve conter preheader quando texto vazio");
    }

    @Test
    @DisplayName("BC01: Layout não quebra com caracteres especiais no body")
    void renderLayout_SpecialCharacters() {
        String body = "<p>Olá {{{name}}}, valor: R$ 1.234,56 & mais</p>";
        String result = EmailTemplateRenderer.renderLayout(body, LOGO_URL, FRONTEND_URL, UNSUBSCRIBE_URL, null);

        assertTrue(containsIgnoreWhitespace(result, body),
                "Deve preservar caracteres especiais e placeholders no body");
    }

    // ---------------------------------------------------------------------------------
    // renderBody() — scenarios por AutomationType
    // ---------------------------------------------------------------------------------

    private record BodyScenario(
            String description,
            AutomationType type,
            Map<String, Object> context,
            String[] requiredElements,
            String[] optionalElements,
            String[] absentElements
    ) {}

    private static Stream<Arguments> provideBodyScenarios() {
        Map<String, Object> orderCtx = new HashMap<>();
        orderCtx.put("customer_name", "Maria");
        orderCtx.put("order_id", "ORD-001");
        orderCtx.put("product_name", "Vela Artesanal");
        orderCtx.put("total_amount", "R$ 89,90");

        Map<String, Object> orderCtxWithTracking = new HashMap<>();
        orderCtxWithTracking.put("customer_name", "Maria");
        orderCtxWithTracking.put("order_id", "ORD-001");
        orderCtxWithTracking.put("product_name", "Vela Artesanal");
        orderCtxWithTracking.put("total_amount", "R$ 89,90");
        orderCtxWithTracking.put("tracking_url", "https://rastreio.com.br/ORD-001");

        Map<String, Object> trackingCtx = new HashMap<>();
        trackingCtx.put("customer_name", "João");
        trackingCtx.put("order_id", "ORD-002");
        trackingCtx.put("tracking_url", "https://rastreio.com.br/ORD-002");

        Map<String, Object> noTrackingCtx = new HashMap<>();
        noTrackingCtx.put("customer_name", "Ana");
        noTrackingCtx.put("order_id", "ORD-003");

        Map<String, Object> rejectedCtx = new HashMap<>();
        rejectedCtx.put("customer_name", "Carlos");
        rejectedCtx.put("order_id", "ORD-004");
        rejectedCtx.put("status_message", "Cartão recusado");
        rejectedCtx.put("checkout_link", "https://loja.com/checkout/ORD-004");

        Map<String, Object> cancelledCtx = new HashMap<>();
        cancelledCtx.put("customer_name", "Beatriz");
        cancelledCtx.put("order_id", "ORD-005");
        cancelledCtx.put("reason", "Solicitação do cliente");

        Map<String, Object> verifyCtx = new HashMap<>();
        verifyCtx.put("name", "Pedro");
        verifyCtx.put("code", "ABC123");

        Map<String, Object> priceDropCtx = new HashMap<>();
        priceDropCtx.put("customer_name", "João");
        priceDropCtx.put("product_name", "Vela Decorativa");
        priceDropCtx.put("new_price", "R$ 59,90");
        priceDropCtx.put("old_price", "R$ 89,90");
        priceDropCtx.put("discount_percentage", "33");
        priceDropCtx.put("product_link", "https://loja.com/produto/123");

        return Stream.of(
                // --- Order confirm without tracking ---
                Arguments.of(new BodyScenario(
                        "CF05: ORDER_CONFIRM — corpo com detalhes do pedido, sem tracking",
                        AutomationType.ORDER_CONFIRM, orderCtx,
                        new String[]{"{{{order_id}}}", "{{{product_name}}}", "{{{total_amount}}}"},
                        new String[]{"Ol\u00e1"},
                        new String[]{"Rastrear", "c\u00f3digo de rastreio", "Tentar novamente"})),

                // --- Order confirm WITH tracking ---
                Arguments.of(new BodyScenario(
                        "CF05b: ORDER_CONFIRM — com tracking_url, nota de rastreio visivel",
                        AutomationType.ORDER_CONFIRM, orderCtxWithTracking,
                        new String[]{"{{{order_id}}}", "{{{product_name}}}", "c\u00f3digo de rastreio", "postado"},
                        new String[]{},
                        new String[]{})),

                // --- Payment confirmed ---
                Arguments.of(new BodyScenario(
                        "CF06: ORDER_PAYMENT_CONFIRMED — corpo com confirmação",
                        AutomationType.ORDER_PAYMENT_CONFIRMED, orderCtx,
                        new String[]{"{{{order_id}}}", "{{{total_amount}}}"},
                        new String[]{"pagamento", "confirmado"},
                        new String[]{"Rastrear", "Tentar novamente"})),

                // --- Out for delivery with tracking ---
                Arguments.of(new BodyScenario(
                        "CF07: ORDER_OUT_FOR_DELIVERY — botão de rastreio presente com tracking_url",
                        AutomationType.ORDER_OUT_FOR_DELIVERY, trackingCtx,
                        new String[]{"{{{tracking_url}}}", "Rastrear Pedido", "{{{order_id}}}"},
                        new String[]{},
                        new String[]{})),

                // --- Out for delivery without tracking ---
                Arguments.of(new BodyScenario(
                        "CF08: ORDER_OUT_FOR_DELIVERY — sem tracking_url, sem botão",
                        AutomationType.ORDER_OUT_FOR_DELIVERY, noTrackingCtx,
                        new String[]{"{{{order_id}}}"},
                        new String[]{},
                        new String[]{"Rastrear"})),

                // --- Shipped with tracking ---
                Arguments.of(new BodyScenario(
                        "CF09: ORDER_SHIPPED — botão de rastreio presente com tracking_url",
                        AutomationType.ORDER_SHIPPED, trackingCtx,
                        new String[]{"{{{tracking_url}}}", "Rastrear Pedido"},
                        new String[]{},
                        new String[]{})),

                // --- Delivered ---
                Arguments.of(new BodyScenario(
                        "CF10: ORDER_DELIVERED — corpo de entrega sem botão",
                        AutomationType.ORDER_DELIVERED, noTrackingCtx,
                        new String[]{"{{{order_id}}}", "entregue"},
                        new String[]{},
                        new String[]{"Rastrear", "Tentar novamente"})),

                // --- Cancelled ---
                Arguments.of(new BodyScenario(
                        "CF11: ORDER_CANCELLED — corpo com motivo do cancelamento",
                        AutomationType.ORDER_CANCELLED, cancelledCtx,
                        new String[]{"{{{order_id}}}", "{{{reason}}}"},
                        new String[]{"cancelado"},
                        new String[]{"Rastrear", "Tentar novamente"})),

                // --- Payment rejected ---
                Arguments.of(new BodyScenario(
                        "CF12: PAYMENT_REJECTED — corpo com status e botão de retry",
                        AutomationType.PAYMENT_REJECTED, rejectedCtx,
                        new String[]{"{{{order_id}}}", "{{{status_message}}}", "{{{checkout_link}}}", "Tentar Novamente"},
                        new String[]{},
                        new String[]{"Rastrear"})),

                // --- User verify ---
                Arguments.of(new BodyScenario(
                        "CF13: USER_VERIFY — corpo de verificação com código",
                        AutomationType.USER_VERIFY, verifyCtx,
                        new String[]{"{{{code}}}", "{{{name}}}"},
                        new String[]{"verifica\u00e7\u00e3o", "c\u00f3digo"},
                        new String[]{"Pedido", "Rastrear"})),

                // --- Password reset ---
                Arguments.of(new BodyScenario(
                        "CF14: PASSWORD_RESET — link de redefinição",
                        AutomationType.PASSWORD_RESET,
                        Map.of("name", "Pedro", "reset_link", "https://loja.com/reset/token123"),
                        new String[]{"{{{reset_link}}}", "{{{name}}}"},
                        new String[]{"senha", "redefinir"},
                        new String[]{"Pedido"})),

                // --- Price drop ---
                Arguments.of(new BodyScenario(
                        "CF15a: PRODUCT_PRICE_DROP — corpo com card de produto, badge e precos",
                        AutomationType.PRODUCT_PRICE_DROP, priceDropCtx,
                        new String[]{"{{{customer_name}}}", "{{{product_name}}}",
                                "{{{product_image}}}", "{{{product_link}}}",
                                "{{{new_price}}}", "{{{old_price}}}",
                                "{{{discount_percentage}}}", "OFF",
                                "background-color:#E74C3C",
                                "Aproveite Agora"},
                        new String[]{},
                        new String[]{"Pedido", "strong>Produto"})),

                // --- Newsletter confirm ---
                Arguments.of(new BodyScenario(
                        "CF15: NEWSLETTER_CONFIRM — corpo de boas-vindas",
                        AutomationType.NEWSLETTER_CONFIRM,
                        Map.of("name", "Ana"),
                        new String[]{"{{{name}}}"},
                        new String[]{"novidades"},
                        new String[]{"Pedido", "Rastrear"})),

                // --- Staff product review ---
                Arguments.of(new BodyScenario(
                        "SPR01: STAFF_PRODUCT_REVIEW — corpo com card minimalista de produto",
                        AutomationType.STAFF_PRODUCT_REVIEW,
                        Map.of("product_name", "Vela Artesanal",
                                "product_image", "https://img.com/vela.jpg",
                                "product_sku", "ARU-12345",
                                "customer_name", "Maria",
                                "rating", "4",
                                "comment_content", "Muito bonita!"),
                        new String[]{"{{{product_image}}}", "{{{product_sku}}}",
                                "SKU:", "font-family:monospace",
                                "{{{rating}}}", "estrelas",
                                "{{{comment_content}}}", "{{{customer_name}}}"},
                        new String[]{},
                        new String[]{"Aproveite", "Tentar novamente"}))
        );
    }

    @ParameterizedTest(name = "{index} — {0}")
    @MethodSource("provideBodyScenarios")
    @DisplayName("renderBody — corpo HTML específico por AutomationType")
    void renderBody_ByAutomationType(BodyScenario scenario) {
        String result = EmailTemplateRenderer.renderBody(scenario.type(), scenario.context());

        // Elementos obrigatórios devem estar presentes
        for (String element : scenario.requiredElements()) {
            assertTrue(result.contains(element),
                    () -> "Elemento obrigatório ausente para " + scenario.type() + ": " + element);
        }

        // Elementos opcionais (quando aplicável) devem estar presentes
        for (String element : scenario.optionalElements()) {
            assertTrue(result.contains(element),
                    () -> "Elemento opcional ausente para " + scenario.type() + ": " + element);
        }

        // Elementos que NÃO devem estar presentes
        for (String element : scenario.absentElements()) {
            assertFalse(result.contains(element),
                    () -> "Elemento proibido presente para " + scenario.type() + ": " + element);
        }
    }

    // ---------------------------------------------------------------------------------
    // buildCustomerItemsHtml — OrderDetailPage-style product rows
    // ---------------------------------------------------------------------------------

    private record CustomerItemsScenario(
            String description,
            List<OrderItem> items,
            int expectedItemCount,
            String[] requiredElements,
            String[] absentElements
    ) {}

    private static Stream<Arguments> provideCustomerItemsScenarios() {
        OrderItem item1 = OrderItem.builder()
                .productTitle("Vela Artesanal")
                .productImage("https://img.com/vela.jpg")
                .price(new BigDecimal("89.90"))
                .quantity(2)
                .color("Dourada")
                .size("M\u00e9dio")
                .build();
        OrderItem item2 = OrderItem.builder()
                .productTitle("Incenso Natural")
                .productImage("https://img.com/incenso.jpg")
                .price(new BigDecimal("29.90"))
                .quantity(1)
                .color("Lavanda")
                .build();

        return Stream.of(
                Arguments.of(new CustomerItemsScenario(
                        "CI01: Lista com 2 items — divisor entre eles",
                        List.of(item1, item2), 2,
                        new String[]{"Vela Artesanal", "Incenso Natural",
                                "Dourada / M\u00e9dio", "Lavanda",
                                "Qtd: 2", "Qtd: 1",
                                "179,80", "29,90",
                                "max-width:56px", "max-height:56px",
                                "border-bottom:1px solid #f3f4f6",
                                "font-weight:600", "border:1px solid #e5e7eb"},
                        new String[]{})),
                Arguments.of(new CustomerItemsScenario(
                        "CI02: Lista vazia — string vazia",
                        List.of(), 0,
                        new String[]{},
                        new String[]{"font-weight:600"})),
                Arguments.of(new CustomerItemsScenario(
                        "CI03: Lista null — string vazia",
                        null, 0,
                        new String[]{},
                        new String[]{"font-weight:600"})),
                Arguments.of(new CustomerItemsScenario(
                        "CI04: Single item — sem divisor",
                        List.of(item1), 1,
                        new String[]{"Vela Artesanal", "Qtd: 2", "179,80"},
                        new String[]{"#f3f4f6"}))
        );
    }

    @ParameterizedTest(name = "{index} — {0}")
    @MethodSource("provideCustomerItemsScenarios")
    @DisplayName("buildCustomerItemsHtml — estilo OrderDetailPage")
    void buildCustomerItemsHtml_OrderDetailPage(CustomerItemsScenario scenario) {
        String result = EmailTemplateRenderer.buildCustomerItemsHtml(scenario.items());

        if (scenario.expectedItemCount() == 0) {
            assertTrue(result.isEmpty(), "Deve retornar string vazia para lista vazia/null");
            return;
        }

        assertAll(
                () -> assertTrue(result.contains("<table"),
                        "Deve conter tabela wrapper"),
                () -> assertTrue(result.contains("border:1px solid #e5e7eb"),
                        "Deve usar borda cinza no container da imagem"),
                () -> assertTrue(result.contains("max-width:56px"),
                        "Imagem deve ter max-width:56px (64sq com padding)"),
                () -> assertTrue(result.contains("font-weight:600"),
                        "Nome do produto deve ter font-weight:600")
        );

        for (String element : scenario.requiredElements()) {
            assertTrue(result.contains(element),
                    () -> "Elemento obrigatório ausente: " + element);
        }
        for (String element : scenario.absentElements()) {
            assertFalse(result.contains(element),
                    () -> "Elemento proibido presente: " + element);
        }
    }

    // ---------------------------------------------------------------------------------
    // buildPriceDropCard — single product card with discount badge
    // ---------------------------------------------------------------------------------

    @Test
    @DisplayName("PD01: buildPriceDropCard tem badge, imagem, precos")
    void buildPriceDropCard_HasBadgeAndImage() {
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("customer_name", "Jo\u00e3o");
        ctx.put("product_name", "Vela Decorativa");
        ctx.put("product_image", "https://img.com/vela.jpg");
        ctx.put("new_price", "R$ 59,90");
        ctx.put("old_price", "R$ 89,90");
        ctx.put("discount_percentage", "33");
        ctx.put("product_link", "https://loja.com/produto/123");

        String result = EmailTemplateRenderer.renderBody(AutomationType.PRODUCT_PRICE_DROP, ctx);

        assertAll(
                () -> assertTrue(result.contains("{{{product_image}}}"),
                        "Deve conter placeholder product_image"),
                () -> assertTrue(result.contains("{{{discount_percentage}}}"),
                        "Deve conter placeholder discount_percentage"),
                () -> assertTrue(result.contains("background-color:#E74C3C"),
                        "Badge deve ter fundo vermelho"),
                () -> assertTrue(result.contains("max-width:72px"),
                        "Imagem do card PRICE_DROP deve ser 80x80"),
                () -> assertTrue(result.contains("Aproveite Agora"),
                        "Deve conter CTA Aproveite Agora"),
                () -> assertTrue(result.contains("text-decoration:line-through"),
                        "Preco antigo deve estar tachado")
        );
    }

    @Test
    @DisplayName("PD02: buildStaffProductCard tem imagem e SKU")
    void buildStaffProductCard_HasImageAndSku() {
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("customer_name", "Admin");
        ctx.put("product_name", "Vela Artesanal");
        ctx.put("product_image", "https://img.com/vela.jpg");
        ctx.put("product_sku", "ARU-12345");
        ctx.put("rating", "5");
        ctx.put("comment_content", "Adorei!");

        String result = EmailTemplateRenderer.renderBody(AutomationType.STAFF_PRODUCT_REVIEW, ctx);

        assertAll(
                () -> assertTrue(result.contains("{{{product_image}}}"),
                        "Deve conter placeholder product_image"),
                () -> assertTrue(result.contains("{{{product_sku}}}"),
                        "Deve conter placeholder product_sku"),
                () -> assertTrue(result.contains("SKU:"),
                        "Deve conter label SKU:"),
                () -> assertTrue(result.contains("font-family:monospace"),
                        "SKU deve usar fonte monospace"),
                () -> assertTrue(result.contains("Uma nova avalia\u00e7\u00e3o"),
                        "Deve manter texto de introducao"),
                () -> assertTrue(result.contains("estrelas"),
                        "Deve conter campo rating")
        );
    }

    @Test
    @DisplayName("BC02: Context nulo não quebra renderBody")
    void renderBody_NullContext() {
        String result = EmailTemplateRenderer.renderBody(AutomationType.ORDER_CONFIRM, null);
        assertNotNull(result);
        assertFalse(result.isEmpty());
    }

    @Test
    @DisplayName("BC03: Context vazio não quebra renderBody")
    void renderBody_EmptyContext() {
        String result = EmailTemplateRenderer.renderBody(AutomationType.ORDER_CONFIRM, Map.of());
        assertNotNull(result);
        assertFalse(result.isEmpty());
    }

    @Test
    @DisplayName("BC04: Tipo sem fallback não retorna nulo")
    void renderBody_DefaultFallback() {
        // Tipos que não têm corpo específico caem no default
        String result = EmailTemplateRenderer.renderBody(AutomationType.CAMPAIGN, Map.of());
        assertNotNull(result);
        assertTrue(result.contains("{{name}}"),
                "Fallback deve ter pelo menos o placeholder name");
    }

    @Test
    @DisplayName("SEC01: renderBody não contém tags script")
    void renderBody_NoScriptTags() {
        Map<String, Object> cleanCtx = Map.of("customer_name", "Test", "order_id", "123");
        String result = EmailTemplateRenderer.renderBody(AutomationType.ORDER_CONFIRM, cleanCtx);
        assertFalse(result.toLowerCase().contains("<script"),
                "Body não deve conter tags script");
    }

    @Test
    @DisplayName("SEC02: renderBody não contém onerror/onclick handlers")
    void renderBody_NoEventHandlers() {
        Map<String, Object> cleanCtx = Map.of("customer_name", "Test", "order_id", "123");
        String result = EmailTemplateRenderer.renderBody(AutomationType.ORDER_CONFIRM, cleanCtx);
        assertFalse(result.contains("onerror="), "Body não deve conter onerror handler");
        assertFalse(result.contains("onclick="), "Body não deve conter onclick handler");
    }

    @Test
    @DisplayName("SOC01: Footer contém ícones PNG hospedados das redes sociais com links corretos")
    void renderLayout_SocialLinksPresent() {
        String result = EmailTemplateRenderer.renderLayout(
                "<p>Teste</p>", LOGO_URL, FRONTEND_URL, UNSUBSCRIBE_URL, null);

        assertAll(
                () -> assertFalse(result.contains("data:image"),
                        "Clientes de e-mail (Gmail/Outlook) bloqueiam data URI — ícones devem ser hospedados"),
                () -> assertTrue(result.contains("src=\"" + FRONTEND_URL + "/images/email/instagram.png\""),
                        "Ícone do Instagram deve ser PNG com URL absoluta"),
                () -> assertTrue(result.contains("src=\"" + FRONTEND_URL + "/images/email/tiktok.png\""),
                        "Ícone do TikTok deve ser PNG com URL absoluta"),
                () -> assertTrue(result.contains("src=\"" + FRONTEND_URL + "/images/email/youtube.png\""),
                        "Ícone do YouTube deve ser PNG com URL absoluta"),
                () -> assertTrue(result.contains("src=\"" + FRONTEND_URL + "/images/email/mercadolivre.png\""),
                        "Ícone do Mercado Livre deve ser PNG com URL absoluta"),
                () -> assertTrue(result.contains("target=\"_blank\""),
                        "Links sociais devem abrir em nova aba"),
                () -> assertTrue(result.contains("rel=\"noopener noreferrer\""),
                        "Links sociais devem ter relnoopener noreferrer"),
                () -> assertTrue(result.contains("width=\"20\" height=\"20\""),
                        "Ícones devem ter dimensões 20x20"),
                () -> assertTrue(result.contains("Instagram"),
                        "Deve conter alt text Instagram"),
                () -> assertTrue(result.contains("TikTok"),
                        "Deve conter alt text TikTok"),
                () -> assertTrue(result.contains("YouTube"),
                        "Deve conter alt text YouTube"),
                () -> assertTrue(result.contains("Mercado Livre"),
                        "Deve conter alt text Mercado Livre")
        );
    }

    // ---------------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------------

    private static boolean containsIgnoreWhitespace(String haystack, String needle) {
        String normalizedHaystack = haystack.replaceAll("\\s+", " ").trim();
        String normalizedNeedle = needle.replaceAll("\\s+", " ").trim();
        return normalizedHaystack.contains(normalizedNeedle);
    }
}
