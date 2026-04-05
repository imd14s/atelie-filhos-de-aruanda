package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.auth.gateway.UserGateway;
import com.atelie.ecommerce.domain.marketing.gateway.EmailCampaignGateway;
import com.atelie.ecommerce.domain.marketing.gateway.NewsletterGateway;
import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.domain.marketing.model.EmailSignature;
import com.atelie.ecommerce.domain.marketing.model.NewsletterSubscriber;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductFavoriteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmailCampaignServiceDDTTest {

    @Mock
    private EmailCampaignGateway campaignGateway;

    @Mock
    private EmailQueueService emailQueueService;

    @Mock
    private NewsletterGateway newsletterGateway;

    @Mock
    private JpaProductFavoriteRepository productFavoriteRepository;

    @Mock
    private UserGateway userGateway;

    @Mock
    private EmailSignatureService signatureService;

    @Mock
    private DynamicConfigService configService;

    @InjectMocks
    private EmailCampaignService service;

    private UUID campaignId;

    @BeforeEach
    void setUp() {
        campaignId = UUID.randomUUID();
    }

    // ========================================================================
    // SEÇÃO 1: Criação de Campanha (T01-T04)
    // ========================================================================

    @Nested
    @DisplayName("Criação de Campanha")
    class CreateCampaign {

        @ParameterizedTest
        @MethodSource("provideCreateScenarios")
        @DisplayName("[CF] {0}")
        void createCampaign_Scenarios(CreateScenario scenario) {
            EmailCampaign campaign = new EmailCampaign();
            campaign.setName(scenario.name());
            campaign.setSubject(scenario.subject());
            campaign.setAudience(scenario.audience());
            campaign.setContent(scenario.content());

            when(campaignGateway.save(any(EmailCampaign.class))).thenAnswer(inv -> {
                EmailCampaign saved = inv.getArgument(0);
                saved.setId(campaignId);
                return saved;
            });

            EmailCampaign result = service.createCampaign(campaign);

            assertNotNull(result);
            assertEquals(scenario.expectedStatus(), result.getStatus());
            assertEquals(scenario.name(), result.getName());
            verify(campaignGateway).save(any(EmailCampaign.class));
        }

        static java.util.stream.Stream<CreateScenario> provideCreateScenarios() {
            return java.util.stream.Stream.of(
                    new CreateScenario("T01: Criar campanha pendente", "Campanha Teste", "Assunto Teste",
                            "NEWSLETTER_SUBSCRIBERS", "Conteúdo HTML", EmailCampaign.CampaignStatus.PENDING),
                    new CreateScenario("T02: Criar campanha com audiência ALL_CUSTOMERS", "Campanha Clientes",
                            "Novidades", "ALL_CUSTOMERS", "Conteúdo", EmailCampaign.CampaignStatus.PENDING),
                    new CreateScenario("T03: Criar campanha com audiência PRODUCT", "Campanha Produto",
                            "Produto favoritado", "PRODUCT:123e4567-e89b-12d3-a456-426614174000",
                            "Conteúdo", EmailCampaign.CampaignStatus.PENDING),
                    new CreateScenario("T04: Criar campanha com conteúdo vazio", "Campanha Vazia",
                            "Sem conteúdo", "NEWSLETTER_SUBSCRIBERS", "", EmailCampaign.CampaignStatus.PENDING)
            );
        }

        record CreateScenario(String description, String name, String subject, String audience,
                String content, EmailCampaign.CampaignStatus expectedStatus) {}
    }

    // ========================================================================
    // SEÇÃO 2: Iniciar Campanha (T05-T10)
    // ========================================================================

    @Nested
    @DisplayName("Iniciar Campanha")
    class StartCampaign {

        @ParameterizedTest
        @MethodSource("provideStartScenarios")
        @DisplayName("[CF] {0}")
        void startCampaign_Scenarios(StartScenario scenario) {
            EmailCampaign campaign = new EmailCampaign();
            campaign.setId(campaignId);
            campaign.setName("Teste");
            campaign.setSubject("Assunto");
            campaign.setAudience(scenario.audience());
            campaign.setContent("Conteúdo");
            campaign.setStatus(scenario.initialStatus());
            campaign.setSignatureId(scenario.signatureId());

            if (scenario.expectedError() == null) {
                when(campaignGateway.findById(campaignId)).thenReturn(Optional.of(campaign));
                when(campaignGateway.save(any(EmailCampaign.class))).thenReturn(campaign);
                when(newsletterGateway.findAll(any(Pageable.class))).thenReturn(
                        new PageImpl<>(scenario.recipients() != null ? scenario.recipients() : List.of()));
                when(configService.requireString("app.frontend-url")).thenReturn("https://app.test.com");
                if (scenario.signatureId() != null) {
                    EmailSignature sig = mock(EmailSignature.class);
                    when(signatureService.findById(scenario.signatureId())).thenReturn(sig);
                    when(signatureService.generateHtml(sig)).thenReturn("<br>Signature");
                }
            } else {
                when(campaignGateway.findById(campaignId)).thenReturn(Optional.of(campaign));
            }

            if (scenario.expectedError() != null) {
                if (scenario.expectedError() == IllegalArgumentException.class) {
                    when(campaignGateway.findById(campaignId)).thenReturn(Optional.empty());
                }
                assertThrows(scenario.expectedError(), () -> service.startCampaign(campaignId));
            } else {
                service.startCampaign(campaignId);

                assertEquals(EmailCampaign.CampaignStatus.SENDING, campaign.getStatus());
                int expectedRecipients = scenario.recipients() != null ? scenario.recipients().size() : 0;
                assertEquals(expectedRecipients, campaign.getTotalRecipients());
                verify(campaignGateway).save(argThat(c -> c.getStatus() == EmailCampaign.CampaignStatus.SENDING));
                verify(emailQueueService, times(expectedRecipients)).save(any(EmailQueue.class));
            }
        }

        static java.util.stream.Stream<StartScenario> provideStartScenarios() {
            List<NewsletterSubscriber> subscribers = List.of(
                    createSubscriber("user1@test.com", "token1", true),
                    createSubscriber("user2@test.com", "token2", true)
            );

            return java.util.stream.Stream.of(
                    new StartScenario("T05: Iniciar campanha pendente com newsletter",
                            EmailCampaign.CampaignStatus.PENDING, "NEWSLETTER_SUBSCRIBERS",
                            subscribers, null, null, null),

                    new StartScenario("T06: Iniciar campanha com ALL_CUSTOMERS",
                            EmailCampaign.CampaignStatus.PENDING, "ALL_CUSTOMERS",
                            null, null, null, null),

                    new StartScenario("T07: Iniciar campanha sem assinatura",
                            EmailCampaign.CampaignStatus.PENDING, "NEWSLETTER_SUBSCRIBERS",
                            subscribers, null, null, null),

                    new StartScenario("T08: Campanha já em envio não pode ser iniciada",
                            EmailCampaign.CampaignStatus.SENDING, "NEWSLETTER_SUBSCRIBERS",
                            subscribers, IllegalStateException.class, "pendentes", null),

                    new StartScenario("T09: Campanha concluída não pode ser iniciada",
                            EmailCampaign.CampaignStatus.COMPLETED, "NEWSLETTER_SUBSCRIBERS",
                            subscribers, IllegalStateException.class, "pendentes", null),

                    new StartScenario("T10: Campanha inexistente lança erro",
                            EmailCampaign.CampaignStatus.PENDING, "NEWSLETTER_SUBSCRIBERS",
                            subscribers, IllegalArgumentException.class, "não encontrada", null)
            );
        }

        record StartScenario(String description, EmailCampaign.CampaignStatus initialStatus,
                String audience, List<NewsletterSubscriber> recipients,
                Class<? extends Exception> expectedError, String errorMessage,
                UUID signatureId) {}
    }

    // ========================================================================
    // SEÇÃO 3: Cancelar Campanha (T11-T14)
    // ========================================================================

    @Nested
    @DisplayName("Cancelar Campanha")
    class CancelCampaign {

        @ParameterizedTest
        @MethodSource("provideCancelScenarios")
        @DisplayName("[CF] {0}")
        void cancelCampaign_Scenarios(CancelScenario scenario) {
            if (scenario.expectedError() == IllegalArgumentException.class) {
                when(campaignGateway.findById(campaignId)).thenReturn(Optional.empty());
            } else {
                EmailCampaign campaign = new EmailCampaign();
                campaign.setId(campaignId);
                campaign.setStatus(scenario.initialStatus());
                when(campaignGateway.findById(campaignId)).thenReturn(Optional.of(campaign));
            }

            if (scenario.expectedError() == null) {
                List<EmailQueue> pendingEmails = List.of(
                        createEmailQueue(campaignId, EmailQueue.EmailStatus.PENDING),
                        createEmailQueue(campaignId, EmailQueue.EmailStatus.PENDING)
                );
                when(emailQueueService.findByCampaignIdAndStatus(campaignId, EmailQueue.EmailStatus.PENDING))
                        .thenReturn(pendingEmails);
                when(campaignGateway.save(any(EmailCampaign.class))).thenAnswer(inv -> inv.getArgument(0));
            }

            if (scenario.expectedError() != null) {
                assertThrows(scenario.expectedError(), () -> service.cancelCampaign(campaignId));
            } else {
                service.cancelCampaign(campaignId);
                verify(emailQueueService, times(2)).save(argThat(
                        q -> q.getStatus() == EmailQueue.EmailStatus.FAILED));
            }
        }

        static java.util.stream.Stream<CancelScenario> provideCancelScenarios() {
            return java.util.stream.Stream.of(
                    new CancelScenario("T11: Cancelar campanha em envio",
                            EmailCampaign.CampaignStatus.SENDING, null, null),

                    new CancelScenario("T12: Campanha pendente não pode ser cancelada",
                            EmailCampaign.CampaignStatus.PENDING,
                            IllegalStateException.class, "em envio"),

                    new CancelScenario("T13: Campanha concluída não pode ser cancelada",
                            EmailCampaign.CampaignStatus.COMPLETED,
                            IllegalStateException.class, "em envio"),

                    new CancelScenario("T14: Campanha inexistente lança erro",
                            EmailCampaign.CampaignStatus.PENDING, IllegalArgumentException.class, "não encontrada")
            );
        }

        record CancelScenario(String description, EmailCampaign.CampaignStatus initialStatus,
                Class<? extends Exception> expectedError, String errorMessage) {}
    }

    // ========================================================================
    // SEÇÃO 4: Atualizar Campanha (T15-T18)
    // ========================================================================

    @Nested
    @DisplayName("Atualizar Campanha")
    class UpdateCampaign {

        @ParameterizedTest
        @MethodSource("provideUpdateScenarios")
        @DisplayName("[CF] {0}")
        void updateCampaign_Scenarios(UpdateScenario scenario) {
            if (scenario.expectedError() == IllegalArgumentException.class) {
                when(campaignGateway.findById(campaignId)).thenReturn(Optional.empty());
            } else {
                EmailCampaign existing = new EmailCampaign();
                existing.setId(campaignId);
                existing.setName("Antigo");
                existing.setSubject("Antigo");
                existing.setAudience("NEWSLETTER_SUBSCRIBERS");
                existing.setContent("Antigo");
                existing.setStatus(scenario.initialStatus());
                when(campaignGateway.findById(campaignId)).thenReturn(Optional.of(existing));
                when(campaignGateway.save(any(EmailCampaign.class))).thenAnswer(inv -> inv.getArgument(0));
            }

            EmailCampaign dto = new EmailCampaign();
            dto.setName("Novo");
            dto.setSubject("Novo Assunto");
            dto.setContent("Novo Conteúdo");

            if (scenario.expectedError() != null) {
                assertThrows(scenario.expectedError(), () -> service.updateCampaign(campaignId, dto));
            } else {
                EmailCampaign result = service.updateCampaign(campaignId, dto);

                assertEquals("Novo", result.getName());
                assertEquals("Novo Assunto", result.getSubject());
                assertEquals("Novo Conteúdo", result.getContent());
            }
        }

        static java.util.stream.Stream<UpdateScenario> provideUpdateScenarios() {
            return java.util.stream.Stream.of(
                    new UpdateScenario("T15: Atualizar campanha pendente",
                            EmailCampaign.CampaignStatus.PENDING, null, null),

                    new UpdateScenario("T16: Atualizar campanha em envio não permitido",
                            EmailCampaign.CampaignStatus.SENDING,
                            IllegalStateException.class, "em envio"),

                    new UpdateScenario("T17: Atualizar campanha concluída não permitido",
                            EmailCampaign.CampaignStatus.COMPLETED,
                            IllegalStateException.class, "concluída"),

                    new UpdateScenario("T18: Campanha inexistente lança erro",
                            EmailCampaign.CampaignStatus.PENDING, IllegalArgumentException.class, "não encontrada")
            );
        }

        record UpdateScenario(String description, EmailCampaign.CampaignStatus initialStatus,
                Class<? extends Exception> expectedError, String errorMessage) {}
    }

    // ========================================================================
    // SEÇÃO 5: Delete e Progresso (T19-T22)
    // ========================================================================

    @Nested
    @DisplayName("Delete e Progresso")
    class DeleteAndProgress {

        @Test
        @DisplayName("[CF] T19: Deletar campanha remove emails pendentes")
        void deleteCampaign_ShouldRemovePendingEmails() {
            when(campaignGateway.existsById(campaignId)).thenReturn(true);
            List<EmailQueue> pendingEmails = List.of(
                    createEmailQueue(campaignId, EmailQueue.EmailStatus.PENDING)
            );
            when(emailQueueService.findByCampaignIdAndStatus(campaignId, EmailQueue.EmailStatus.PENDING))
                    .thenReturn(pendingEmails);

            service.deleteCampaign(campaignId);

            verify(campaignGateway).deleteById(campaignId);
            verify(emailQueueService).deleteAll(pendingEmails);
        }

        @Test
        @DisplayName("[BC] T20: Deletar campanha inexistente lança erro")
        void deleteCampaign_NotFound_ShouldThrow() {
            when(campaignGateway.existsById(campaignId)).thenReturn(false);

            assertThrows(IllegalArgumentException.class, () -> service.deleteCampaign(campaignId));
        }

        @Test
        @DisplayName("[CF] T21: Atualizar progresso da campanha")
        void updateCampaignProgress_ShouldUpdateSentCount() {
            EmailCampaign campaign = new EmailCampaign();
            campaign.setId(campaignId);
            campaign.setTotalRecipients(10);
            campaign.setStatus(EmailCampaign.CampaignStatus.SENDING);

            when(campaignGateway.findById(campaignId)).thenReturn(Optional.of(campaign));
            when(emailQueueService.countByCampaignIdAndStatus(campaignId, EmailQueue.EmailStatus.SENT))
                    .thenReturn(5L);
            when(campaignGateway.save(any(EmailCampaign.class))).thenReturn(campaign);

            service.updateCampaignProgress(campaignId);

            assertEquals(5, campaign.getSentCount());
            assertNotEquals(EmailCampaign.CampaignStatus.COMPLETED, campaign.getStatus());
        }

        @Test
        @DisplayName("[CF] T22: Atualizar progresso completa campanha quando todos enviados")
        void updateCampaignProgress_ShouldCompleteWhenAllSent() {
            EmailCampaign campaign = new EmailCampaign();
            campaign.setId(campaignId);
            campaign.setTotalRecipients(5);
            campaign.setStatus(EmailCampaign.CampaignStatus.SENDING);

            when(campaignGateway.findById(campaignId)).thenReturn(Optional.of(campaign));
            when(emailQueueService.countByCampaignIdAndStatus(campaignId, EmailQueue.EmailStatus.SENT))
                    .thenReturn(5L);
            when(campaignGateway.save(any(EmailCampaign.class))).thenReturn(campaign);

            service.updateCampaignProgress(campaignId);

            assertEquals(EmailCampaign.CampaignStatus.COMPLETED, campaign.getStatus());
        }
    }

    // ========================================================================
    // SEÇÃO 6: Consulta e Listagem (T23-T26)
    // ========================================================================

    @Nested
    @DisplayName("Consulta e Listagem")
    class QueryAndList {

        @Test
        @DisplayName("[CF] T23: Obter status da campanha existente")
        void getCampaignStatus_Existing_ShouldReturn() {
            EmailCampaign campaign = new EmailCampaign();
            campaign.setId(campaignId);
            campaign.setStatus(EmailCampaign.CampaignStatus.SENDING);

            when(campaignGateway.findById(campaignId)).thenReturn(Optional.of(campaign));

            EmailCampaign result = service.getCampaignStatus(campaignId);

            assertEquals(EmailCampaign.CampaignStatus.SENDING, result.getStatus());
        }

        @Test
        @DisplayName("[BC] T24: Obter status de campanha inexistente lança erro")
        void getCampaignStatus_NotFound_ShouldThrow() {
            when(campaignGateway.findById(campaignId)).thenReturn(Optional.empty());

            assertThrows(IllegalArgumentException.class, () -> service.getCampaignStatus(campaignId));
        }

        @Test
        @DisplayName("[CF] T25: Listar todas as campanhas")
        void listAll_ShouldReturnAll() {
            List<EmailCampaign> campaigns = List.of(
                    new EmailCampaign(), new EmailCampaign()
            );
            when(campaignGateway.findAll()).thenReturn(campaigns);

            List<EmailCampaign> result = service.listAll();

            assertEquals(2, result.size());
        }

        @Test
        @DisplayName("[CF] T26: Enviar mensagem manual")
        void sendManualMessage_ShouldEnqueueEmails() {
            List<NewsletterSubscriber> subscribers = List.of(
                    createSubscriber("user1@test.com", "token1", true)
            );
            when(newsletterGateway.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(subscribers));
            when(campaignGateway.save(any(EmailCampaign.class))).thenAnswer(inv -> {
                EmailCampaign c = inv.getArgument(0);
                c.setId(campaignId);
                return c;
            });
            when(configService.get(anyString(), anyString())).thenReturn("https://app.test.com");

            service.sendManualMessage("Assunto Manual", "Conteúdo Manual", "NEWSLETTER_SUBSCRIBERS");

            verify(campaignGateway, times(2)).save(any(EmailCampaign.class));
            verify(emailQueueService).save(argThat(email ->
                    email.getType().equals("AUTOMATION") &&
                    email.getStatus() == EmailQueue.EmailStatus.PENDING));
        }
    }

    // ========================================================================
    // HELPERS
    // ========================================================================

    private static NewsletterSubscriber createSubscriber(String email, String token, boolean verified) {
        NewsletterSubscriber sub = new NewsletterSubscriber();
        sub.setEmail(email);
        sub.setVerificationToken(token);
        sub.setEmailVerified(verified);
        return sub;
    }

    private static EmailQueue createEmailQueue(UUID campaignId, EmailQueue.EmailStatus status) {
        EmailQueue email = new EmailQueue();
        email.setCampaignId(campaignId);
        email.setStatus(status);
        email.setRecipient("test@test.com");
        return email;
    }
}
