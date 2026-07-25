package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;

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
                () -> assertTrue(result.contains("Cancelar inscri\u00e7\u00e3o"),
                        "Deve conter link de cancelamento de inscrição"),
                () -> assertTrue(result.contains(scenario.unsubscribeUrl()),
                        "Deve conter URL de unsubscribe"),
                () -> assertTrue(result.contains(scenario.frontendUrl() + "/privacidade"),
                        "Deve conter link para política de privacidade"),
                () -> assertTrue(containsIgnoreWhitespace(result, scenario.bodyContent()),
                        "Deve conter o conteúdo do body passado"),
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

        return Stream.of(
                // --- Order confirm ---
                Arguments.of(new BodyScenario(
                        "CF05: ORDER_CONFIRM — corpo com detalhes do pedido",
                        AutomationType.ORDER_CONFIRM, orderCtx,
                        new String[]{"{{{order_id}}}", "{{{product_name}}}", "{{{total_amount}}}"},
                        new String[]{"Olá"},
                        new String[]{"Rastrear", "Tentar novamente"})),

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

                // --- Newsletter confirm ---
                Arguments.of(new BodyScenario(
                        "CF15: NEWSLETTER_CONFIRM — corpo de boas-vindas",
                        AutomationType.NEWSLETTER_CONFIRM,
                        Map.of("name", "Ana"),
                        new String[]{"{{{name}}}"},
                        new String[]{"novidades"},
                        new String[]{"Pedido", "Rastrear"}))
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
    @DisplayName("SOC01: Footer contém ícones SVG das redes sociais com links corretos")
    void renderLayout_SocialLinksPresent() {
        String result = EmailTemplateRenderer.renderLayout(
                "<p>Teste</p>", LOGO_URL, FRONTEND_URL, UNSUBSCRIBE_URL, null);

        assertAll(
                () -> assertTrue(result.contains("data:image/svg+xml;utf8,"),
                        "Deve conter SVG data URI para ícones sociais"),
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
