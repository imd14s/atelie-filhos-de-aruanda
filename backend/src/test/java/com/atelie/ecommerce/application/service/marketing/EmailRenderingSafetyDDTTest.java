package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Year;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.domain.marketing.gateway.EmailQueueGateway;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.domain.marketing.model.EmailSignature;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import com.atelie.ecommerce.domain.order.model.OrderItem;

/**
 * DDT — invariantes de segurança e robustez do HTML de e-mail.
 * <ul>
 *   <li>Valores digitados por clientes (nome, mensagem, comentário) não podem injetar HTML.</li>
 *   <li>HTML gerado pelo próprio sistema ({@code order_items}) continua renderizado.</li>
 *   <li>Campos da assinatura são escapados.</li>
 *   <li>Copyright usa o ano corrente; item sem foto não gera {@code <img src="">}.</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
class EmailRenderingSafetyDDTTest {

    private static final String RECIPIENT = "cliente@example.com";

    @Mock
    private EmailQueueService emailQueueService;

    @Mock
    private EmailQueueGateway emailQueueGateway;

    @Mock
    private EmailTemplateService templateService;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private CommunicationService communicationService;

    // ---------------------------------------------------------------------------------
    // ESC — placeholders do corpo são escapados (vetor: HTML injection / phishing)
    // ---------------------------------------------------------------------------------

    private record EscapeScenario(
            String description,
            String contextKey,
            String maliciousValue,
            String expectedEscaped,
            String forbiddenRaw,
            String securityLevel
    ) {}

    private static Stream<Arguments> provideEscapeScenarios() {
        return Stream.of(
                Arguments.of(new EscapeScenario(
                        "ESC01: link de phishing no nome do cliente",
                        "customer_name",
                        "<a href=\"https://evil.example\">Clique aqui</a>",
                        "&lt;a href=&quot;https://evil.example&quot;&gt;Clique aqui&lt;/a&gt;",
                        "<a href=\"https://evil.example\">",
                        "HIGH")),
                Arguments.of(new EscapeScenario(
                        "ESC02: script na mensagem de contato",
                        "customer_message",
                        "<script>alert(1)</script>",
                        "&lt;script&gt;alert(1)&lt;/script&gt;",
                        "<script>",
                        "HIGH")),
                Arguments.of(new EscapeScenario(
                        "ESC03: imagem com onerror no comentário",
                        "comment",
                        "<img src=x onerror=alert(1)>",
                        "&lt;img src=x onerror=alert(1)&gt;",
                        "<img src=x",
                        "HIGH")),
                Arguments.of(new EscapeScenario(
                        "ESC04: texto comum com & permanece legível",
                        "customer_name",
                        "Maria & João",
                        "Maria &amp; João",
                        "Maria & João",
                        "LOW")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideEscapeScenarios")
    @DisplayName("ESC: valores de placeholder são escapados no corpo do e-mail")
    void sendAutomation_EscapesPlaceholderValues(final EscapeScenario scenario) {
        String content = "<p>Valor: {{{" + scenario.contextKey() + "}}}</p>";
        stubTemplate(content);

        Map<String, Object> context = new HashMap<>();
        context.put(scenario.contextKey(), scenario.maliciousValue());

        String sentContent = sendAndCaptureContent(AutomationType.ADMIN_NEW_CONTACT, context);

        assertAll(scenario.description() + " [" + scenario.securityLevel() + "]",
                () -> assertTrue(sentContent.contains(scenario.expectedEscaped()),
                        "Valor deve chegar escapado: " + sentContent),
                () -> assertFalse(sentContent.contains(scenario.forbiddenRaw()),
                        "Valor bruto não pode aparecer no HTML: " + sentContent));
    }

    @Test
    @DisplayName("ESC05: order_items (HTML gerado pelo sistema) não é escapado")
    void sendAutomation_KeepsSystemGeneratedOrderItemsHtml() {
        stubTemplate("<div>{{{order_items}}}</div>");
        String itemsHtml = "<table><tr><td>Vela</td></tr></table>";

        Map<String, Object> context = new HashMap<>();
        context.put("order_items", itemsHtml);

        String sentContent = sendAndCaptureContent(AutomationType.ORDER_CONFIRM, context);

        assertEquals("<div>" + itemsHtml + "</div>", sentContent);
    }

    @Test
    @DisplayName("ESC06: assunto não é escapado (texto puro, não HTML)")
    void sendAutomation_DoesNotEscapeSubject() {
        EmailTemplate template = EmailTemplate.builder()
                .subject("Pedido de {{{customer_name}}}")
                .content("<p>ok</p>")
                .build();
        when(templateService.getByAutomationType(any())).thenReturn(template);
        when(emailQueueService.save(any(EmailQueue.class))).thenAnswer(invocation -> invocation.getArgument(0));

        communicationService.sendAutomation(AutomationType.ADMIN_NEW_CONTACT, RECIPIENT,
                Map.of("customer_name", "Maria & João"));

        ArgumentCaptor<EmailQueue> captor = ArgumentCaptor.forClass(EmailQueue.class);
        verify(emailQueueService).save(captor.capture());
        assertEquals("Pedido de Maria & João", captor.getValue().getSubject());
    }

    // ---------------------------------------------------------------------------------
    // SIG — campos da assinatura escapados
    // ---------------------------------------------------------------------------------

    @Test
    @DisplayName("SIG01: campos da assinatura não injetam HTML")
    void generateHtml_EscapesSignatureFields() {
        EmailSignatureService signatureService = new EmailSignatureService(null, null, null, null, null);
        EmailSignature signature = EmailSignature.builder()
                .id(UUID.randomUUID())
                .ownerName("<b>Dona</b>")
                .role("Artesã")
                .storeName("Ateliê")
                .motto("<script>alert(1)</script>")
                .whatsapp("(11) 99999-9999")
                .email("contato@example.com")
                .storeUrl("https://example.com")
                .logoUrl("https://example.com/logo.png")
                .build();

        String html = signatureService.generateHtml(signature);

        assertAll(
                () -> assertFalse(html.contains("<script>"), "Lema não pode conter script cru"),
                () -> assertFalse(html.contains("<b>Dona</b>"), "Nome não pode conter HTML cru"),
                () -> assertTrue(html.contains("&lt;b&gt;Dona&lt;/b&gt;"), "Nome deve ser escapado"));
    }

    // ---------------------------------------------------------------------------------
    // LAY — layout: copyright e item sem foto
    // ---------------------------------------------------------------------------------

    @Test
    @DisplayName("LAY01: copyright usa o ano corrente")
    void renderLayout_UsesCurrentYearInCopyright() {
        String html = EmailTemplateRenderer.renderLayout("<p>x</p>",
                "https://example.com/logo.png", "https://example.com",
                "https://example.com/unsubscribe", null);

        assertTrue(html.contains("© " + Year.now().getValue() + " Ateliê Filhos de Aruanda"),
                "Copyright deve exibir o ano corrente");
    }

    @Test
    @DisplayName("LAY02: item sem foto não gera <img src=\"\"> (ícone quebrado)")
    void buildCustomerItemsHtml_ItemWithoutImage_OmitsEmptyImg() {
        OrderItem item = OrderItem.builder()
                .productTitle("Guia sem foto")
                .price(new BigDecimal("10.00"))
                .quantity(1)
                .build();

        String html = EmailTemplateRenderer.buildCustomerItemsHtml(List.of(item));

        assertAll(
                () -> assertFalse(html.contains("src=\"\""), "Não deve haver img com src vazio"),
                () -> assertTrue(html.contains("Guia sem foto"), "Item continua listado"));
    }

    // ---------------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------------

    /** Stubs the template lookup with the given body and a plain subject. */
    private void stubTemplate(final String content) {
        EmailTemplate template = EmailTemplate.builder()
                .subject("Assunto " + UUID.randomUUID())
                .content(content)
                .build();
        when(templateService.getByAutomationType(any())).thenReturn(template);
        when(emailQueueService.save(any(EmailQueue.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    /** Sends the automation and returns the body content enqueued. */
    private String sendAndCaptureContent(final AutomationType type, final Map<String, Object> context) {
        communicationService.sendAutomation(type, RECIPIENT, context);
        ArgumentCaptor<EmailQueue> captor = ArgumentCaptor.forClass(EmailQueue.class);
        verify(emailQueueService).save(captor.capture());
        return captor.getValue().getContent();
    }
}
