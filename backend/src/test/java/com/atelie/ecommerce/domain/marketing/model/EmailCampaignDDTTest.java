package com.atelie.ecommerce.domain.marketing.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class EmailCampaignDDTTest {

    @Nested
    @DisplayName("Criação de EmailCampaign")
    class CreateEmailCampaign {

        @ParameterizedTest
        @MethodSource("provideValidScenarios")
        @DisplayName("[CF] {0}")
        void createValidEmailCampaign(CampaignScenario scenario) {
            EmailCampaign campaign = EmailCampaign.builder()
                    .id(scenario.id())
                    .name(scenario.name())
                    .subject(scenario.subject())
                    .content(scenario.content())
                    .status(scenario.status())
                    .totalRecipients(scenario.totalRecipients())
                    .sentCount(scenario.sentCount())
                    .audience(scenario.audience())
                    .signatureId(scenario.signatureId())
                    .scheduledAt(scenario.scheduledAt())
                    .createdAt(scenario.createdAt())
                    .updatedAt(scenario.updatedAt())
                    .build();

            assertEquals(scenario.id(), campaign.getId());
            assertEquals(scenario.name(), campaign.getName());
            assertEquals(scenario.subject(), campaign.getSubject());
            assertEquals(scenario.content(), campaign.getContent());
            assertEquals(scenario.status(), campaign.getStatus());
            assertEquals(scenario.totalRecipients(), campaign.getTotalRecipients());
            assertEquals(scenario.sentCount(), campaign.getSentCount());
            assertEquals(scenario.audience(), campaign.getAudience());
            assertEquals(scenario.signatureId(), campaign.getSignatureId());
            assertEquals(scenario.scheduledAt(), campaign.getScheduledAt());
            assertEquals(scenario.createdAt(), campaign.getCreatedAt());
            assertEquals(scenario.updatedAt(), campaign.getUpdatedAt());
        }

        static Stream<CampaignScenario> provideValidScenarios() {
            LocalDateTime now = LocalDateTime.now();
            return Stream.of(
                    new CampaignScenario("T01: Campanha completa PENDING",
                            UUID.randomUUID(), "Black Friday 2024", "Ofertas imperdíveis!",
                            "<html><body>Conteúdo da campanha</body></html>",
                            EmailCampaign.CampaignStatus.PENDING, 1000, 0, "todos_clientes",
                            UUID.randomUUID(), now.plusDays(1), now, now),

                    new CampaignScenario("T02: Campanha em envio SENDING",
                            UUID.randomUUID(), "Natal 2024", "Feliz Natal!",
                            "<html><body>Conteúdo natalino</body></html>",
                            EmailCampaign.CampaignStatus.SENDING, 5000, 2500, "clientes_ativos",
                            null, null, now.minusHours(2), now.minusHours(1)),

                    new CampaignScenario("T03: Campanha pausada PAUSED",
                            UUID.randomUUID(), "Promoção Verão", "Verão com descontos",
                            "<html><body>Conteúdo verão</body></html>",
                            EmailCampaign.CampaignStatus.PAUSED, 2000, 500, "segmento_a",
                            UUID.randomUUID(), null, now.minusDays(5), now.minusDays(3))
            );
        }

        record CampaignScenario(String description, UUID id, String name, String subject,
                                String content, EmailCampaign.CampaignStatus status,
                                Integer totalRecipients, Integer sentCount, String audience,
                                UUID signatureId, LocalDateTime scheduledAt,
                                LocalDateTime createdAt, LocalDateTime updatedAt) {}
    }

    @Nested
    @DisplayName("Transições de Status")
    class StatusTransitions {

        @ParameterizedTest
        @MethodSource("provideStatusScenarios")
        @DisplayName("[CF] {0}")
        void validStatusTransitions(StatusScenario scenario) {
            EmailCampaign campaign = EmailCampaign.builder()
                    .status(scenario.fromStatus())
                    .build();

            campaign.setStatus(scenario.toStatus());

            assertEquals(scenario.toStatus(), campaign.getStatus());
        }

        static Stream<StatusScenario> provideStatusScenarios() {
            return Stream.of(
                    new StatusScenario("T04: PENDING → SENDING",
                            EmailCampaign.CampaignStatus.PENDING, EmailCampaign.CampaignStatus.SENDING),
                    new StatusScenario("T05: SENDING → PAUSED",
                            EmailCampaign.CampaignStatus.SENDING, EmailCampaign.CampaignStatus.PAUSED),
                    new StatusScenario("T06: PAUSED → SENDING",
                            EmailCampaign.CampaignStatus.PAUSED, EmailCampaign.CampaignStatus.SENDING),
                    new StatusScenario("T07: SENDING → COMPLETED",
                            EmailCampaign.CampaignStatus.SENDING, EmailCampaign.CampaignStatus.COMPLETED),
                    new StatusScenario("T08: SENDING → FAILED",
                            EmailCampaign.CampaignStatus.SENDING, EmailCampaign.CampaignStatus.FAILED),
                    new StatusScenario("T09: PAUSED → FAILED",
                            EmailCampaign.CampaignStatus.PAUSED, EmailCampaign.CampaignStatus.FAILED),
                    new StatusScenario("T10: FAILED → PENDING",
                            EmailCampaign.CampaignStatus.FAILED, EmailCampaign.CampaignStatus.PENDING)
            );
        }

        record StatusScenario(String description, EmailCampaign.CampaignStatus fromStatus,
                              EmailCampaign.CampaignStatus toStatus) {}
    }

    @Nested
    @DisplayName("Validação de Conteúdo")
    class ContentValidation {

        @ParameterizedTest
        @MethodSource("provideContentScenarios")
        @DisplayName("[BC] {0}")
        void validateContent(ContentScenario scenario) {
            EmailCampaign campaign = EmailCampaign.builder()
                    .content(scenario.content())
                    .build();

            assertEquals(scenario.content(), campaign.getContent());
        }

        static Stream<ContentScenario> provideContentScenarios() {
            return Stream.of(
                    new ContentScenario("T11: HTML válido", "<html><body><h1>Olá</h1></body></html>"),
                    new ContentScenario("T12: Texto simples", "Olá, confira nossas ofertas!"),
                    new ContentScenario("T13: Conteúdo vazio", ""),
                    new ContentScenario("T14: Conteúdo nulo", null),
                    new ContentScenario("T15: HTML com variáveis", "<p>Olá {{nome}}, seu desconto é {{desconto}}%</p>"),
                    new ContentScenario("T16: Conteúdo muito longo", "x".repeat(10000))
            );
        }

        record ContentScenario(String description, String content) {}
    }

    @Nested
    @DisplayName("Validação de Recipients/SentCount")
    class RecipientsValidation {

        @ParameterizedTest
        @MethodSource("provideRecipientsScenarios")
        @DisplayName("[BC] {0}")
        void validateRecipients(RecipientsScenario scenario) {
            EmailCampaign campaign = EmailCampaign.builder()
                    .totalRecipients(scenario.totalRecipients())
                    .sentCount(scenario.sentCount())
                    .build();

            assertEquals(scenario.totalRecipients(), campaign.getTotalRecipients());
            assertEquals(scenario.sentCount(), campaign.getSentCount());
        }

        static Stream<RecipientsScenario> provideRecipientsScenarios() {
            return Stream.of(
                    new RecipientsScenario("T17: Zero destinatários", 0, 0),
                    new RecipientsScenario("T18: Um destinatário", 1, 0),
                    new RecipientsScenario("T19: Todos enviados", 1000, 1000),
                    new RecipientsScenario("T20: Parcialmente enviado", 1000, 500),
                    new RecipientsScenario("T21: SentCount maior que total (inconsistente)", 100, 200),
                    new RecipientsScenario("T22: Valores negativos", -1, -5),
                    new RecipientsScenario("T23: totalRecipients nulo", null, 0),
                    new RecipientsScenario("T24: sentCount nulo", 1000, null)
            );
        }

        record RecipientsScenario(String description, Integer totalRecipients, Integer sentCount) {}
    }

    @Nested
    @DisplayName("Validação de Agendamento")
    class SchedulingValidation {

        @ParameterizedTest
        @MethodSource("provideSchedulingScenarios")
        @DisplayName("[BC] {0}")
        void validateScheduling(SchedulingScenario scenario) {
            EmailCampaign campaign = EmailCampaign.builder()
                    .scheduledAt(scenario.scheduledAt())
                    .build();

            assertEquals(scenario.scheduledAt(), campaign.getScheduledAt());
        }

        static Stream<SchedulingScenario> provideSchedulingScenarios() {
            LocalDateTime now = LocalDateTime.now();
            return Stream.of(
                    new SchedulingScenario("T25: Agendamento futuro", now.plusDays(7)),
                    new SchedulingScenario("T26: Agendamento passado", now.minusDays(1)),
                    new SchedulingScenario("T27: Agendamento agora", now),
                    new SchedulingScenario("T28: Sem agendamento", null)
            );
        }

        record SchedulingScenario(String description, LocalDateTime scheduledAt) {}
    }

    @Nested
    @DisplayName("Validação de Subject")
    class SubjectValidation {

        @ParameterizedTest
        @MethodSource("provideSubjectScenarios")
        @DisplayName("[BC] {0}")
        void validateSubject(SubjectScenario scenario) {
            EmailCampaign campaign = EmailCampaign.builder()
                    .subject(scenario.subject())
                    .build();

            assertEquals(scenario.subject(), campaign.getSubject());
        }

        static Stream<SubjectScenario> provideSubjectScenarios() {
            return Stream.of(
                    new SubjectScenario("T29: Subject normal", "Ofertas da semana!"),
                    new SubjectScenario("T30: Subject vazio", ""),
                    new SubjectScenario("T31: Subject nulo", null),
                    new SubjectScenario("T32: Subject longo", "Promoção: " + "x".repeat(200)),
                    new SubjectScenario("T33: Subject com emojis", "🔥 Ofertas imperdíveis! 🎉"),
                    new SubjectScenario("T34: Subject com caracteres especiais", "Ofertas <especiais> & 'únicas'")
            );
        }

        record SubjectScenario(String description, String subject) {}
    }

    @Nested
    @DisplayName("Segurança - XSS e Injection")
    class SecurityValidation {

        @ParameterizedTest
        @MethodSource("provideSecurityScenarios")
        @DisplayName("[SI] {0}")
        void securityTests(SecurityScenario scenario) {
            EmailCampaign campaign = EmailCampaign.builder()
                    .name(scenario.value())
                    .subject(scenario.value())
                    .content(scenario.value())
                    .audience(scenario.value())
                    .build();

            assertEquals(scenario.value(), campaign.getName());
            assertEquals(scenario.value(), campaign.getSubject());
            assertEquals(scenario.value(), campaign.getContent());
            assertEquals(scenario.value(), campaign.getAudience());
        }

        static Stream<SecurityScenario> provideSecurityScenarios() {
            return Stream.of(
                    new SecurityScenario("T35: XSS script tag", "<script>alert('xss')</script>"),
                    new SecurityScenario("T36: XSS img onerror", "<img src=x onerror=alert(1)>"),
                    new SecurityScenario("T37: SQL injection OR", "'; OR '1'='1"),
                    new SecurityScenario("T38: SQL injection UNION", "UNION SELECT * FROM campaigns"),
                    new SecurityScenario("T39: HTML entities", "&lt;script&gt;alert(1)&lt;/script&gt;"),
                    new SecurityScenario("T40: Null byte injection", "test\u0000payload"),
                    new SecurityScenario("T41: JavaScript protocol", "javascript:alert(1)"),
                    new SecurityScenario("T42: Event handler injection", "<div onclick=alert(1)>click</div>"),
                    new SecurityScenario("T43: iframe injection", "<iframe src='evil.com'></iframe>")
            );
        }

        record SecurityScenario(String description, String value) {}
    }

    @Nested
    @DisplayName("Edge Cases")
    class EdgeCases {

        @Test
        @DisplayName("[BC] T44: Todos os campos nulos")
        void allFieldsNull() {
            EmailCampaign campaign = EmailCampaign.builder().build();

            assertNull(campaign.getId());
            assertNull(campaign.getName());
            assertNull(campaign.getSubject());
            assertNull(campaign.getContent());
            assertNull(campaign.getStatus());
            assertNull(campaign.getTotalRecipients());
            assertNull(campaign.getSentCount());
            assertNull(campaign.getAudience());
            assertNull(campaign.getSignatureId());
            assertNull(campaign.getScheduledAt());
            assertNull(campaign.getCreatedAt());
            assertNull(campaign.getUpdatedAt());
        }

        @Test
        @DisplayName("[BC] T45: Nome com whitespace only")
        void whitespaceOnlyName() {
            EmailCampaign campaign = EmailCampaign.builder()
                    .name("   ")
                    .subject("   ")
                    .build();

            assertEquals("   ", campaign.getName());
            assertEquals("   ", campaign.getSubject());
        }

        @Test
        @DisplayName("[BC] T46: Status COMPLETED")
        void completedStatus() {
            EmailCampaign campaign = EmailCampaign.builder()
                    .status(EmailCampaign.CampaignStatus.COMPLETED)
                    .totalRecipients(1000)
                    .sentCount(1000)
                    .build();

            assertEquals(EmailCampaign.CampaignStatus.COMPLETED, campaign.getStatus());
            assertEquals(1000, campaign.getTotalRecipients());
            assertEquals(1000, campaign.getSentCount());
        }

        @Test
        @DisplayName("[BC] T47: Status FAILED com sentCount parcial")
        void failedStatusWithPartialSent() {
            EmailCampaign campaign = EmailCampaign.builder()
                    .status(EmailCampaign.CampaignStatus.FAILED)
                    .totalRecipients(1000)
                    .sentCount(750)
                    .build();

            assertEquals(EmailCampaign.CampaignStatus.FAILED, campaign.getStatus());
            assertEquals(750, campaign.getSentCount());
        }
    }

    @Nested
    @DisplayName("Teste de Imutabilidade")
    class ImmutabilityTest {

        @Test
        @DisplayName("[CF] T48: Builder cria objetos independentes")
        void builderCreatesIndependentObjects() {
            EmailCampaign campaign1 = EmailCampaign.builder()
                    .name("Campanha A")
                    .status(EmailCampaign.CampaignStatus.PENDING)
                    .build();

            EmailCampaign campaign2 = EmailCampaign.builder()
                    .name("Campanha B")
                    .status(EmailCampaign.CampaignStatus.SENDING)
                    .build();

            assertNotEquals(campaign1.getName(), campaign2.getName());
            assertNotEquals(campaign1.getStatus(), campaign2.getStatus());
        }

        @Test
        @DisplayName("[CF] T49: toString não lança exceção")
        void toStringWorks() {
            EmailCampaign campaign = EmailCampaign.builder()
                    .id(UUID.randomUUID())
                    .name("Test Campaign")
                    .subject("Test Subject")
                    .status(EmailCampaign.CampaignStatus.PENDING)
                    .build();

            String result = campaign.toString();
            assertNotNull(result);
            assertTrue(result.contains("Test Campaign"));
        }

        @Test
        @DisplayName("[CF] T50: equals e hashCode funcionam")
        void equalsAndHashCode() {
            UUID id = UUID.randomUUID();
            EmailCampaign campaign1 = EmailCampaign.builder().id(id).name("A").build();
            EmailCampaign campaign2 = EmailCampaign.builder().id(id).name("A").build();
            EmailCampaign campaign3 = EmailCampaign.builder().id(id).name("B").build();

            assertEquals(campaign1, campaign2);
            assertEquals(campaign1.hashCode(), campaign2.hashCode());
            assertNotEquals(campaign1, campaign3);
        }

        @Test
        @DisplayName("[CF] T51: Todos os status do enum são válidos")
        void allEnumStatusesValid() {
            for (EmailCampaign.CampaignStatus status : EmailCampaign.CampaignStatus.values()) {
                EmailCampaign campaign = EmailCampaign.builder()
                        .status(status)
                        .build();
                assertEquals(status, campaign.getStatus());
            }
        }

        @Test
        @DisplayName("[CF] T52: Audience com segmentação complexa")
        void complexAudienceSegmentation() {
            String complexAudience = "{\"segment\":\"premium\",\"minPurchases\":3,\"lastPurchaseDays\":30}";
            EmailCampaign campaign = EmailCampaign.builder()
                    .audience(complexAudience)
                    .build();

            assertEquals(complexAudience, campaign.getAudience());
        }
    }
}
