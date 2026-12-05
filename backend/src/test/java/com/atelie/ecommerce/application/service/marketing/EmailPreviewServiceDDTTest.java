package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.dto.marketing.EmailPreviewRequest;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;

/** DDT — EmailPreviewService: prévia com cenário e envio de teste ao próprio admin. */
@ExtendWith(MockitoExtension.class)
class EmailPreviewServiceDDTTest {

    private static final String ADMIN_EMAIL = "admin@test.com";

    @Mock
    private EmailRenderPipeline pipeline;

    @Mock
    private EmailSampleScenarioCatalog catalog;

    @Mock
    private EmailService emailService;

    private EmailPreviewService previewService;

    private final EmailPreviewRequest request = new EmailPreviewRequest(
            AutomationType.ORDER_CONFIRM, "Pedido {{{order_id}}}", "<p>{{{customer_name}}}</p>", null, "large_order");

    private final Map<String, Object> context = Map.of("order_id", "AFA-1", "customer_name", "Maria");

    @BeforeEach
    void setUp() {
        previewService = new EmailPreviewService(pipeline, catalog, emailService);
    }

    private RenderedEmail stubRender() {
        RenderedEmail rendered = new RenderedEmail("Pedido AFA-1", "<html></html>", "Maria", "u", List.of(), 13);
        when(catalog.buildContext(AutomationType.ORDER_CONFIRM, "large_order")).thenReturn(context);
        when(pipeline.render("Pedido {{{order_id}}}", "<p>{{{customer_name}}}</p>", context, null, ADMIN_EMAIL))
                .thenReturn(rendered);
        return rendered;
    }

    @Test
    @DisplayName("PRV01: prévia usa o contexto do cenário escolhido e o conteúdo em edição")
    void preview_UsesScenarioContext() throws Exception {
        RenderedEmail rendered = stubRender();

        assertEquals(rendered, previewService.preview(request, ADMIN_EMAIL));
        verify(emailService, never()).deliver(anyString(), any(RenderedEmail.class));
    }

    @Test
    @DisplayName("PRV02: assunto nulo vira vazio, sem quebrar a prévia")
    void preview_NullSubject() {
        EmailPreviewRequest noSubject = new EmailPreviewRequest(null, null, "<p>x</p>", null, null);
        when(catalog.buildContext(null, null)).thenReturn(Map.of());
        RenderedEmail rendered = new RenderedEmail("", "<html></html>", "x", "u", List.of(), 13);
        when(pipeline.render("", "<p>x</p>", Map.of(), null, ADMIN_EMAIL)).thenReturn(rendered);

        assertEquals(rendered, previewService.preview(noSubject, ADMIN_EMAIL));
    }

    @Test
    @DisplayName("TST01: envio de teste vai para o admin com [TESTE] no assunto")
    void sendTest_DeliversToRequesterWithTestPrefix() throws Exception {
        stubRender();

        RenderedEmail sent = previewService.sendTest(request, ADMIN_EMAIL);

        ArgumentCaptor<RenderedEmail> captor = ArgumentCaptor.forClass(RenderedEmail.class);
        verify(emailService).deliver(eq(ADMIN_EMAIL), captor.capture());
        assertAll(
                () -> assertEquals("[TESTE] Pedido AFA-1", captor.getValue().subject()),
                () -> assertEquals(captor.getValue(), sent));
    }

    @Test
    @DisplayName("TST02: segundo envio em menos de 30s é bloqueado")
    void sendTest_CooldownBlocksSecondSend() throws Exception {
        stubRender();
        previewService.sendTest(request, ADMIN_EMAIL);

        assertThrows(BusinessException.class, () -> previewService.sendTest(request, ADMIN_EMAIL));
        verify(emailService, times(1)).deliver(anyString(), any(RenderedEmail.class));
    }

    @Test
    @DisplayName("TST03: bloqueio é por usuário")
    void sendTest_CooldownIsPerUser() throws Exception {
        stubRender();
        when(pipeline.render("Pedido {{{order_id}}}", "<p>{{{customer_name}}}</p>", context, null, "outro@test.com"))
                .thenReturn(new RenderedEmail("Pedido AFA-1", "<html></html>", "", "u", List.of(), 13));

        previewService.sendTest(request, ADMIN_EMAIL);
        previewService.sendTest(request, "outro@test.com");

        verify(emailService, times(2)).deliver(anyString(), any(RenderedEmail.class));
    }

    @Test
    @DisplayName("TST04: usuário sem e-mail não pode enviar teste")
    void sendTest_BlankRequester_IsRejected() throws Exception {
        assertThrows(BusinessException.class, () -> previewService.sendTest(request, " "));
        verify(emailService, never()).deliver(anyString(), any(RenderedEmail.class));
    }

    @Test
    @DisplayName("TST05: falha no envio libera nova tentativa (não consome o bloqueio)")
    void sendTest_FailureDoesNotConsumeCooldown() throws Exception {
        stubRender();
        org.mockito.Mockito.doThrow(new IllegalStateException("SMTP fora"))
                .doNothing()
                .when(emailService).deliver(eq(ADMIN_EMAIL), any(RenderedEmail.class));

        assertThrows(BusinessException.class, () -> previewService.sendTest(request, ADMIN_EMAIL));
        previewService.sendTest(request, ADMIN_EMAIL);

        verify(emailService, times(2)).deliver(eq(ADMIN_EMAIL), any(RenderedEmail.class));
    }
}
