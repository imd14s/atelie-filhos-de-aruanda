package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;

import java.util.Map;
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

/**
 * DDT — texto de prévia (preheader) escrito pelo admin no modelo ou na campanha.
 * Vazio mantém o texto automático extraído do corpo.
 */
@ExtendWith(MockitoExtension.class)
class EmailCustomPreheaderDDTTest {

    private static final String FRONTEND_URL = "https://loja.example.com";
    private static final String RECIPIENT = "cliente@example.com";
    private static final String BODY = "<p>Olá, Maria Silva! Obrigado por se cadastrar.</p>";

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

    private static Stream<Arguments> provideResolutionScenarios() {
        String longText = "a".repeat(200);
        return Stream.of(
                Arguments.of("PRH01: texto escrito substitui o automático",
                        "Seu código chegou. Ele vale por 15 minutos.",
                        "Seu código chegou. Ele vale por 15 minutos."),
                Arguments.of("PRH02: nulo usa o texto extraído do corpo",
                        null, "Olá, Maria Silva! Obrigado por se cadastrar."),
                Arguments.of("PRH03: só espaços usa o texto extraído do corpo",
                        "   ", "Olá, Maria Silva! Obrigado por se cadastrar."),
                Arguments.of("PRH04: espaços e quebras de linha são normalizados",
                        "  Frete grátis\n  hoje   ", "Frete grátis hoje"),
                Arguments.of("PRH05: texto longo é cortado em 150 caracteres",
                        longText, "a".repeat(150)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideResolutionScenarios")
    @DisplayName("PRH01-05: resolução do texto de prévia no e-mail final")
    void renderFinal_resolvesPreheader(final String description, final String preheader, final String expected) {
        RenderedEmail rendered = pipeline.renderFinal("Assunto", BODY, preheader, null, RECIPIENT);

        assertEquals(expected, rendered.preheader(), description);
    }

    @Test
    @DisplayName("PRH06: variáveis do texto de prévia são substituídas como no assunto")
    void render_substitutesPreheaderPlaceholders() {
        RenderedEmail rendered = pipeline.render("Bem-vinda", BODY,
                "{{customer_name}}, seu código {{{code}}} chegou", Map.of("customer_name", "Maria", "code", "482913"),
                null, RECIPIENT);

        assertAll(
                () -> assertEquals("Maria, seu código 482913 chegou", rendered.preheader()),
                () -> assertTrue(rendered.unfilledPlaceholders().isEmpty()));
    }

    @Test
    @DisplayName("PRH07: variável sem valor no texto de prévia aparece como pendência")
    void render_reportsUnfilledPreheaderPlaceholder() {
        RenderedEmail rendered = pipeline.render("Bem-vinda", BODY, "Oi {{apelido}}", Map.of(), null, RECIPIENT);

        assertTrue(rendered.unfilledPlaceholders().contains("apelido"));
    }

    @Test
    @DisplayName("PRH08: HTML no texto de prévia é escapado e não vira marcação")
    void renderFinal_escapesPreheaderHtml() {
        RenderedEmail rendered = pipeline.renderFinal("Assunto", BODY, "<script>alert(1)</script> Oferta",
                null, RECIPIENT);

        assertAll(
                () -> assertFalse(rendered.html().contains("<script>alert(1)</script>")),
                () -> assertTrue(rendered.html().contains("&lt;script&gt;")));
    }

    @Test
    @DisplayName("PRH09: após o texto, espaçadores invisíveis impedem que o corpo apareça na prévia")
    void renderFinal_padsPreheaderAgainstBodyLeak() {
        RenderedEmail rendered = pipeline.renderFinal("Assunto", BODY, "Frete grátis hoje", null, RECIPIENT);
        String html = rendered.html();
        int textIndex = html.indexOf("Frete grátis hoje");

        assertAll(
                () -> assertTrue(textIndex >= 0),
                () -> assertTrue(html.indexOf("&zwnj;&nbsp;", textIndex) > textIndex,
                        "Espaçadores devem vir logo após o texto de prévia"),
                () -> assertTrue(html.indexOf("&zwnj;&nbsp;") < html.indexOf("<table"),
                        "Espaçadores ficam dentro do bloco oculto, antes do conteúdo visível"));
    }

    @Test
    @DisplayName("PRH10: sem texto de prévia, o caminho antigo continua igual (compatibilidade)")
    void renderFinal_legacySignatureKeepsAutomaticPreheader() {
        RenderedEmail legacy = pipeline.renderFinal("Assunto", BODY, null, RECIPIENT);
        RenderedEmail explicitNull = pipeline.renderFinal("Assunto", BODY, null, null, RECIPIENT);

        assertAll(
                () -> assertEquals(explicitNull.preheader(), legacy.preheader()),
                () -> assertEquals(explicitNull.html(), legacy.html()));
    }
}
