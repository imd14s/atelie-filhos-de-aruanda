package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.auth.gateway.UserGateway;
import com.atelie.ecommerce.domain.marketing.gateway.EmailCampaignGateway;
import com.atelie.ecommerce.domain.marketing.gateway.EmailQueueGateway;
import com.atelie.ecommerce.domain.marketing.gateway.NewsletterGateway;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import com.atelie.ecommerce.domain.marketing.model.NewsletterSubscriber;
import com.atelie.ecommerce.domain.media.MediaCleanupRegistrar;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductFavoriteRepository;

/**
 * DDT — o texto de prévia escrito no modelo segue até o e-mail entregue:
 * modelo → fila (variáveis substituídas) → montagem final.
 */
@DisplayName("DDT: Texto de prévia do modelo até o envio")
class EmailPreheaderFlowDDTTest {

    private static final String RECIPIENT = "maria@example.com";

    @Test
    @DisplayName("FLW01: automação grava na fila o texto de prévia do modelo com as variáveis substituídas")
    void sendAutomation_queuesSubstitutedPreheader() throws Exception {
        EmailQueueService queueService = mock(EmailQueueService.class);
        EmailQueueGateway queueGateway = mock(EmailQueueGateway.class);
        EmailTemplateService templateService = mock(EmailTemplateService.class);
        EmailService emailService = mock(EmailService.class);
        EmailTemplate template = EmailTemplate.builder().subject("Seu código").content("<p>Olá {{name}}</p>")
                .preheader("{{name}}, use o código {{{code}}} em até 15 minutos").active(true).build();
        when(templateService.getByAutomationType(AutomationType.USER_VERIFY)).thenReturn(template);
        when(queueGateway.existsByRecipientAndSubject(anyString(), anyString())).thenReturn(false);
        when(queueService.save(any(EmailQueue.class))).thenAnswer(invocation -> invocation.getArgument(0));
        CommunicationService service = new CommunicationService(queueService, queueGateway, templateService,
                emailService);

        service.sendAutomation(AutomationType.USER_VERIFY, RECIPIENT, Map.of("name", "Maria", "code", "482913"),
                EmailQueue.EmailPriority.LOW);

        ArgumentCaptor<EmailQueue> captor = ArgumentCaptor.forClass(EmailQueue.class);
        verify(queueService).save(captor.capture());
        assertEquals("Maria, use o código 482913 em até 15 minutos", captor.getValue().getPreheader());
    }

    @Test
    @DisplayName("FLW02: modelo sem texto de prévia grava nulo na fila (texto automático no envio)")
    void sendAutomation_withoutPreheaderQueuesNull() throws Exception {
        EmailQueueService queueService = mock(EmailQueueService.class);
        EmailQueueGateway queueGateway = mock(EmailQueueGateway.class);
        EmailTemplateService templateService = mock(EmailTemplateService.class);
        EmailTemplate template = EmailTemplate.builder().subject("Seu código").content("<p>Olá</p>")
                .preheader("  ").active(true).build();
        when(templateService.getByAutomationType(AutomationType.USER_VERIFY)).thenReturn(template);
        when(queueService.save(any(EmailQueue.class))).thenAnswer(invocation -> invocation.getArgument(0));
        CommunicationService service = new CommunicationService(queueService, queueGateway, templateService,
                mock(EmailService.class));

        service.sendAutomation(AutomationType.USER_VERIFY, RECIPIENT, Map.of(), EmailQueue.EmailPriority.LOW);

        ArgumentCaptor<EmailQueue> captor = ArgumentCaptor.forClass(EmailQueue.class);
        verify(queueService).save(captor.capture());
        assertNull(captor.getValue().getPreheader());
    }

    @Test
    @DisplayName("FLW03: envio da fila repassa o texto de prévia para a montagem final")
    void sendEmail_passesQueuedPreheaderToPipeline() throws Exception {
        EmailRenderPipeline pipeline = mock(EmailRenderPipeline.class);
        RenderedEmail rendered = new RenderedEmail("Seu código", "<html></html>", "Pré", "u", List.of(), 13);
        UUID signatureId = UUID.randomUUID();
        when(pipeline.renderFinal("Seu código", "<p>x</p>", "Pré", signatureId, RECIPIENT)).thenReturn(rendered);
        EmailService service = spy(new EmailService(mock(DynamicConfigService.class), pipeline,
                mock(EmailConfigService.class), null, "", 0));
        doNothing().when(service).deliver(eq(RECIPIENT), any(RenderedEmail.class));
        EmailQueue email = EmailQueue.builder().recipient(RECIPIENT).subject("Seu código").content("<p>x</p>")
                .preheader("Pré").signatureId(signatureId).build();

        service.sendEmail(email);

        verify(service).deliver(RECIPIENT, rendered);
    }

    @Test
    @DisplayName("FLW04: mensagem para uma audiência copia o texto de prévia para cada e-mail da fila")
    void sendManualMessage_copiesPreheaderToQueue() {
        EmailCampaignGateway campaignGateway = mock(EmailCampaignGateway.class);
        EmailQueueService queueService = mock(EmailQueueService.class);
        NewsletterGateway newsletterGateway = mock(NewsletterGateway.class);
        DynamicConfigService configService = mock(DynamicConfigService.class);
        NewsletterSubscriber subscriber = new NewsletterSubscriber();
        subscriber.setEmail(RECIPIENT);
        subscriber.setVerificationToken("token-1");
        subscriber.setEmailVerified(true);
        when(newsletterGateway.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(subscriber)));
        when(campaignGateway.save(any(EmailCampaign.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(configService.get(anyString(), anyString())).thenReturn("https://loja.example.com");
        EmailCampaignService service = new EmailCampaignService(campaignGateway, queueService, newsletterGateway,
                mock(JpaProductFavoriteRepository.class), mock(UserGateway.class), mock(EmailSignatureService.class),
                configService, mock(MediaCleanupRegistrar.class));

        service.sendManualMessage("Novidades", "<p>x</p>", "Coleção nova no ar", "NEWSLETTER_SUBSCRIBERS");

        ArgumentCaptor<EmailCampaign> campaignCaptor = ArgumentCaptor.forClass(EmailCampaign.class);
        verify(campaignGateway, org.mockito.Mockito.atLeastOnce()).save(campaignCaptor.capture());
        ArgumentCaptor<EmailQueue> queueCaptor = ArgumentCaptor.forClass(EmailQueue.class);
        verify(queueService).save(queueCaptor.capture());
        assertAll(
                () -> assertEquals("Coleção nova no ar", queueCaptor.getValue().getPreheader()),
                () -> assertEquals("Coleção nova no ar", campaignCaptor.getValue().getPreheader()));
    }

    @Test
    @DisplayName("FLW05: dados do modelo preservam o texto de prévia")
    void templateBuilder_keepsPreheader() {
        EmailTemplate template = EmailTemplate.builder().name("Boas-vindas").preheader("Frete grátis hoje").build();

        assertAll(
                () -> assertEquals("Frete grátis hoje", template.getPreheader()),
                () -> assertEquals("Boas-vindas", template.getName()));
    }
}
