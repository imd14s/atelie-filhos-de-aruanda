package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;

/**
 * DDT — cenários de dados simulados para a prévia de e-mails.
 * Também funciona como auditoria estrutural: todo tipo de automação, com cada
 * cenário, deve renderizar o corpo padrão sem placeholder pendente nem imagem embutida.
 */
@ExtendWith(MockitoExtension.class)
class EmailSampleScenarioCatalogDDTTest {

    private static final String FRONTEND_URL = "https://loja.example.com";
    private static final String BACKEND_URL = "https://api.example.com";

    @Mock
    private ProductGateway productGateway;

    @Mock
    private DynamicConfigService configService;

    private EmailSampleScenarioCatalog catalog;
    private EmailRenderPipeline pipeline;

    @BeforeEach
    void setUp() {
        lenient().when(configService.get("app.frontend-url", EmailSampleScenarioCatalog.DEFAULT_FRONTEND_URL))
                .thenReturn(FRONTEND_URL);
        lenient().when(configService.get("BACKEND_URL", EmailSampleScenarioCatalog.DEFAULT_BACKEND_URL))
                .thenReturn(BACKEND_URL);
        lenient().when(configService.requireString("app.frontend-url")).thenReturn(FRONTEND_URL);
        lenient().when(configService.getString(anyString())).thenReturn("secret");
        lenient().when(productGateway.findByActiveTrue(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        catalog = new EmailSampleScenarioCatalog(productGateway, configService);
        pipeline = new EmailRenderPipeline(configService, mock(EmailSignatureService.class));
    }

    // ---------------------------------------------------------------------------------
    // AUD — auditoria de todos os tipos × cenários
    // ---------------------------------------------------------------------------------

    private static Stream<Arguments> provideAllTypes() {
        return Arrays.stream(AutomationType.values()).map(Arguments::of);
    }

    @ParameterizedTest(name = "AUD: {0}")
    @MethodSource("provideAllTypes")
    @DisplayName("AUD: corpo padrão de cada tipo, com cada cenário, sem placeholder pendente")
    void everyTypeAndScenario_RendersWithoutUnfilledPlaceholders(final AutomationType type) {
        List<String> failures = new ArrayList<>();
        for (EmailSampleScenarioCatalog.SampleScenario scenario : catalog.listScenarios(type)) {
            Map<String, Object> context = catalog.buildContext(type, scenario.id());
            String editorBody = EmailTemplateRenderer.renderBody(type, Map.of());
            RenderedEmail rendered = pipeline.render("Assunto", editorBody, context, null, "a@example.com");

            if (!rendered.unfilledPlaceholders().isEmpty()) {
                failures.add(scenario.id() + " pendentes=" + rendered.unfilledPlaceholders());
            }
            if (rendered.html().contains("data:image")) {
                failures.add(scenario.id() + " contém data:image");
            }
        }
        assertTrue(failures.isEmpty(), type + " → " + failures);
    }

    // ---------------------------------------------------------------------------------
    // SCN — lista de cenários por tipo
    // ---------------------------------------------------------------------------------

    private record ListScenario(String description, AutomationType type, List<String> expectedIds) {}

    private static Stream<Arguments> provideListScenarios() {
        List<String> orderIds = List.of("default", "large_order", "with_tracking", "long_name", "malicious");
        List<String> genericIds = List.of("default", "long_name", "malicious");
        return Stream.of(
                Arguments.of(new ListScenario("SCN01: pedido do cliente", AutomationType.ORDER_CONFIRM, orderIds)),
                Arguments.of(new ListScenario("SCN02: pedido da equipe", AutomationType.STAFF_ORDER_PLACED, orderIds)),
                Arguments.of(new ListScenario("SCN03: redefinição de senha", AutomationType.PASSWORD_RESET, genericIds)),
                Arguments.of(new ListScenario("SCN04: alerta de equipe", AutomationType.STAFF_STOCK_NEGATIVE, genericIds)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideListScenarios")
    @DisplayName("SCN: cenários de pedido só aparecem em tipos de pedido")
    void listScenarios_ByType(final ListScenario scenario) {
        List<String> ids = catalog.listScenarios(scenario.type()).stream()
                .map(EmailSampleScenarioCatalog.SampleScenario::id).toList();
        assertEquals(scenario.expectedIds(), ids, scenario.description());
    }

    // ---------------------------------------------------------------------------------
    // CTX — conteúdo dos cenários
    // ---------------------------------------------------------------------------------

    @Test
    @DisplayName("CTX01: itens do pedido usam produtos ativos reais, com imagem absoluta")
    void buildContext_UsesRealActiveProducts() {
        Product product = mock(Product.class);
        when(product.getTitle()).thenReturn("Guia de Oxóssi");
        when(product.getPrice()).thenReturn(new BigDecimal("49.90"));
        when(product.getImageUrl()).thenReturn("/api/media/public/guia.webp");
        Page<Product> page = new PageImpl<>(List.of(product));
        when(productGateway.findByActiveTrue(any(Pageable.class))).thenReturn(page);

        Map<String, Object> context = catalog.buildContext(AutomationType.ORDER_CONFIRM, "default");
        String items = String.valueOf(context.get("order_items"));

        assertAll(
                () -> assertTrue(items.contains("Guia de Oxóssi"), "produto real"),
                () -> assertTrue(items.contains(BACKEND_URL + "/api/media/public/guia.webp"), "imagem absoluta"));
    }

    @Test
    @DisplayName("CTX02: catálogo vazio usa produtos de exemplo")
    void buildContext_EmptyCatalog_UsesFallbackProducts() {
        Map<String, Object> context = catalog.buildContext(AutomationType.ORDER_CONFIRM, "default");

        assertFalse(String.valueOf(context.get("order_items")).isBlank());
    }

    @Test
    @DisplayName("CTX03: pedido grande tem 10 itens, cupom e frete")
    void buildContext_LargeOrder() {
        Map<String, Object> context = catalog.buildContext(AutomationType.ORDER_CONFIRM, "large_order");
        String items = String.valueOf(context.get("order_items"));
        int rows = items.split("Qtd:", -1).length - 1;

        assertAll(
                () -> assertEquals(10, rows, "10 itens"),
                () -> assertTrue(context.containsKey("discount_amount"), "cupom"),
                () -> assertTrue(context.containsKey("shipping_amount"), "frete"));
    }

    @Test
    @DisplayName("CTX04: equipe recebe tabela de itens da equipe")
    void buildContext_StaffOrder_UsesStaffTable() {
        Map<String, Object> staff = catalog.buildContext(AutomationType.STAFF_ORDER_PLACED, "default");
        Map<String, Object> customer = catalog.buildContext(AutomationType.ORDER_CONFIRM, "default");

        assertFalse(staff.get("order_items").equals(customer.get("order_items")));
    }

    @Test
    @DisplayName("CTX05: links simulados são absolutos para a loja")
    void buildContext_LinksAreAbsolute() {
        Map<String, Object> context = catalog.buildContext(AutomationType.PASSWORD_RESET, "default");

        assertTrue(String.valueOf(context.get("reset_link")).startsWith(FRONTEND_URL));
    }

    @Test
    @DisplayName("CTX06: cenário malicioso contém HTML que deve sair escapado")
    void buildContext_Malicious() {
        Map<String, Object> context = catalog.buildContext(AutomationType.ADMIN_NEW_CONTACT, "malicious");
        RenderedEmail rendered = pipeline.render("Assunto", "<p>{{{customer_message}}}</p>",
                context, null, "a@example.com");

        assertAll(
                () -> assertTrue(String.valueOf(context.get("customer_message")).contains("<script>")),
                () -> assertFalse(rendered.html().contains("<script>alert")));
    }

    @Test
    @DisplayName("CTX07: cenário desconhecido cai no padrão")
    void buildContext_UnknownScenario_FallsBackToDefault() {
        assertEquals(catalog.buildContext(AutomationType.PASSWORD_RESET, "default"),
                catalog.buildContext(AutomationType.PASSWORD_RESET, "nao-existe"));
    }
}
