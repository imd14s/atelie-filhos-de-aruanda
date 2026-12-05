package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.marketing.model.EmailSignature;

/**
 * DDT — EmailRenderPipeline: caminho único de montagem do e-mail final,
 * compartilhado pela prévia do painel e pelo envio real.
 */
@ExtendWith(MockitoExtension.class)
class EmailRenderPipelineDDTTest {

    private static final String FRONTEND_URL = "https://loja.example.com";
    private static final String RECIPIENT = "cliente+tag@example.com";

    @Mock
    private DynamicConfigService configService;

    @Mock
    private EmailSignatureService signatureService;

    private EmailRenderPipeline pipeline;

    @BeforeEach
    void setUp() {
        lenient().when(configService.requireString("app.frontend-url")).thenReturn(FRONTEND_URL);
        lenient().when(configService.getString(anyString())).thenReturn("unsubscribe-secret-for-tests");
        pipeline = new EmailRenderPipeline(configService, signatureService);
    }

    // ---------------------------------------------------------------------------------
    // SUB — substituição de placeholders
    // ---------------------------------------------------------------------------------

    private record SubstitutionScenario(
            String description,
            String subjectTemplate,
            String contentTemplate,
            Map<String, Object> context,
            String expectedSubject,
            String expectedInHtml,
            String forbiddenInHtml
    ) {}

    private static Stream<Arguments> provideSubstitutionScenarios() {
        return Stream.of(
                Arguments.of(new SubstitutionScenario(
                        "SUB01: chaves triplas e duplas são substituídas",
                        "Pedido {{{order_id}}}",
                        "<p>Olá {{customer_name}}, pedido {{{order_id}}}</p>",
                        Map.of("order_id", "AFA-1", "customer_name", "Maria"),
                        "Pedido AFA-1",
                        "Olá Maria, pedido AFA-1",
                        "{{")),
                Arguments.of(new SubstitutionScenario(
                        "SUB02: corpo é escapado, assunto não",
                        "Oi {{{customer_name}}}",
                        "<p>{{{customer_name}}}</p>",
                        Map.of("customer_name", "Ana & <b>Bia</b>"),
                        "Oi Ana & <b>Bia</b>",
                        "Ana &amp; &lt;b&gt;Bia&lt;/b&gt;",
                        "<b>Bia</b>")),
                Arguments.of(new SubstitutionScenario(
                        "SUB03: order_items (HTML do sistema) não é escapado",
                        "Itens",
                        "<div>{{{order_items}}}</div>",
                        Map.of("order_items", "<table><tr><td>Vela</td></tr></table>"),
                        "Itens",
                        "<div><table><tr><td>Vela</td></tr></table></div>",
                        "&lt;table")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideSubstitutionScenarios")
    @DisplayName("SUB: placeholders substituídos como no envio real")
    void render_SubstitutesPlaceholders(final SubstitutionScenario scenario) {
        RenderedEmail rendered = pipeline.render(scenario.subjectTemplate(), scenario.contentTemplate(),
                scenario.context(), null, RECIPIENT);

        assertAll(scenario.description(),
                () -> assertEquals(scenario.expectedSubject(), rendered.subject()),
                () -> assertTrue(rendered.html().contains(scenario.expectedInHtml()), rendered.html()),
                () -> assertFalse(rendered.html().contains(scenario.forbiddenInHtml()),
                        "Não deveria conter: " + scenario.forbiddenInHtml()));
    }

    @Test
    @DisplayName("SUB04: placeholders sem valor são listados como não preenchidos")
    void render_ReportsUnfilledPlaceholders() {
        RenderedEmail rendered = pipeline.render("Pedido {{{order_id}}}",
                "<p>{{{customer_name}}} {{tracking_url}} {{{customer_name}}}</p>",
                Map.of("order_id", "1"), null, RECIPIENT);

        assertEquals(List.of("customer_name", "tracking_url"), rendered.unfilledPlaceholders());
    }

    // ---------------------------------------------------------------------------------
    // FID — fidelidade: prévia e envio usam o mesmo layout
    // ---------------------------------------------------------------------------------

    @Test
    @DisplayName("FID01: render() == renderFinal() do conteúdo já substituído (mesmo caminho do envio)")
    void render_MatchesFinalRenderOfSubstitutedContent() {
        // sem segredo: o token de descadastro (que contém a hora) não varia entre as duas chamadas
        when(configService.getString(anyString())).thenReturn("");
        Map<String, Object> context = new HashMap<>();
        context.put("customer_name", "Maria & João");
        String content = "<p>Olá {{{customer_name}}}, obrigado!</p>";

        RenderedEmail preview = pipeline.render("Assunto", content, context, null, RECIPIENT);
        RenderedEmail sent = pipeline.renderFinal("Assunto",
                EmailRenderPipeline.substituteBody(content, context), null, RECIPIENT);

        assertEquals(sent.html(), preview.html());
    }

    @Test
    @DisplayName("FID02: layout completo — preheader, logo padrão, descadastro com token e e-mail codificado")
    void renderFinal_BuildsFullLayout() {
        RenderedEmail rendered = pipeline.renderFinal("Assunto",
                "<p>Seu pedido foi confirmado com sucesso.</p>", null, RECIPIENT);

        assertAll(
                () -> assertEquals("Seu pedido foi confirmado com sucesso.", rendered.preheader()),
                () -> assertTrue(rendered.html().contains("Seu pedido foi confirmado com sucesso."), "corpo"),
                () -> assertTrue(rendered.html().contains(FRONTEND_URL + "/logo.png"), "logo padrão"),
                () -> assertTrue(rendered.unsubscribeLink().startsWith(FRONTEND_URL + "/unsubscribe?token="),
                        "descadastro com token"),
                () -> assertTrue(rendered.unsubscribeLink().endsWith("&email=cliente%2Btag%40example.com"),
                        "e-mail codificado"),
                () -> assertEquals(rendered.html().getBytes(StandardCharsets.UTF_8).length, rendered.sizeBytes()));
    }

    @Test
    @DisplayName("FID03: assinatura aplica logo e bloco de assinatura")
    void renderFinal_AppliesSignature() {
        UUID signatureId = UUID.randomUUID();
        EmailSignature signature = EmailSignature.builder().id(signatureId)
                .logoUrl("https://cdn.example.com/assinatura.png").build();
        when(signatureService.findById(signatureId)).thenReturn(signature);
        when(signatureService.generateHtml(signature)).thenReturn("<table id=\"sig\"></table>");

        RenderedEmail rendered = pipeline.renderFinal("Assunto", "<p>Oi</p>", signatureId, RECIPIENT);

        assertAll(
                () -> assertTrue(rendered.html().contains("https://cdn.example.com/assinatura.png")),
                () -> assertTrue(rendered.html().contains("<table id=\"sig\"></table>")));
    }

    @Test
    @DisplayName("FID04: sem segredo de descadastro, usa link simples")
    void renderFinal_WithoutSecret_UsesPlainUnsubscribe() {
        when(configService.getString(anyString())).thenReturn("");

        RenderedEmail rendered = pipeline.renderFinal("Assunto", "<p>Oi</p>", null, RECIPIENT);

        assertEquals(FRONTEND_URL + "/unsubscribe", rendered.unsubscribeLink());
    }

    // ---------------------------------------------------------------------------------
    // PRE — preheader
    // ---------------------------------------------------------------------------------

    private static Stream<Arguments> providePreheaderScenarios() {
        String longText = "a".repeat(130);
        return Stream.of(
                Arguments.of("PRE01: nulo", null, ""),
                Arguments.of("PRE02: só tags", "<p></p>", ""),
                Arguments.of("PRE03: remove tags e entidades", "<p>Olá&nbsp;<b>Maria</b></p>", "Olá Maria"),
                Arguments.of("PRE04: corta em 120 caracteres", "<p>" + longText + "</p>",
                        "a".repeat(120) + "…"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("providePreheaderScenarios")
    @DisplayName("PRE: texto de pré-visualização extraído do corpo")
    void extractPreheader_Scenarios(final String description, final String html, final String expected) {
        assertEquals(expected, EmailRenderPipeline.extractPreheader(html), description);
    }
}
