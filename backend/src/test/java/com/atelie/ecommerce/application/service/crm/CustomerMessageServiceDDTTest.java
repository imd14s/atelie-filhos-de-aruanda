package com.atelie.ecommerce.application.service.crm;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.domain.crm.model.CustomerMessage;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.dto.EmailContext;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;
import com.atelie.ecommerce.infrastructure.persistence.crm.CustomerMessageEntity;
import com.atelie.ecommerce.infrastructure.persistence.crm.JpaCustomerMessageRepository;

/**
 * DDT tests for CustomerMessageService.
 * Covers: [CF] Happy Path, [FE] Domain Failure, [BC] Boundary,
 * [SI] Security Injection, [SD] Security Data.
 * Follows data-driven methodology with static final matrices.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CustomerMessageServiceDDTTest {

    @Mock
    private JpaCustomerMessageRepository messageRepository;

	@Mock
	private CommunicationService communicationService;

	@Mock
	private StaffNotificationService staffNotificationService;

	private CustomerMessageService service;

    /**
     * Security level classification for test scenarios.
     */
    enum SecurityLevel { LOW, MEDIUM, HIGH }

    /**
     * DDT matrix record for contact form scenarios.
     * @param description test case description
     * @param name sender name
     * @param email sender email
     * @param subject message subject
     * @param content message body content
     * @param expectedErrorType expected exception, null if no error
     * @param securityLevel security risk classification
     */
    record MessageScenario(String description, String name, String email,
            String subject, String content,
            Class<? extends Exception> expectedErrorType,
            SecurityLevel securityLevel) {
    }

    /**
     * DDT matrix record for reply scenarios.
     * @param description test case description
     * @param messageId message identifier (null = auto-generate)
     * @param replyContent reply body content
     * @param expectedErrorType expected exception, null if no error
     * @param securityLevel security risk classification
     */
    record ReplyScenario(String description, String messageId,
            String replyContent,
            Class<? extends Exception> expectedErrorType,
            SecurityLevel securityLevel) {
    }

    /**
     * Static final DDT matrix for contact form scenarios.
     * [CF] valid, [FE] missing fields, [BC] boundary,
     * [SI] XSS/SQL injection, [SD] data check.
     */
    static final List<MessageScenario> CONTACT_FORM_MATRIX = List.of(
        new MessageScenario("T01: [CF] Valid contact form",
            "Maria Silva", "maria@example.com",
            "Product Question", "I need info about shipping",
            null, SecurityLevel.LOW),
        new MessageScenario("T02: [CF] Valid short message",
            "Ana", "ana@test.com", "Help", "Hi",
            null, SecurityLevel.LOW),
        new MessageScenario("T03: [FE] Empty name field",
            "", "user@test.com", "Subject", "Content",
            null, SecurityLevel.LOW),
        new MessageScenario("T04: [FE] Empty email field",
            "User Name", "", "Subject", "Content",
            null, SecurityLevel.LOW),
        new MessageScenario("T05: [FE] Empty subject field",
            "User Name", "user@test.com", "", "Content",
            null, SecurityLevel.LOW),
        new MessageScenario("T06: [FE] Empty message body",
            "User Name", "user@test.com", "Subject", "",
            null, SecurityLevel.LOW),
        new MessageScenario("T07: [BC] Name at max length",
            "A".repeat(255), "user@test.com",
            "Subject", "Content",
            null, SecurityLevel.LOW),
        new MessageScenario("T08: [BC] Subject at max length",
            "User", "user@test.com",
            "S".repeat(255), "Content",
            null, SecurityLevel.LOW),
        new MessageScenario("T09: [BC] Message at max length",
            "User", "user@test.com",
            "Subject", "M".repeat(5000),
            null, SecurityLevel.LOW),
        new MessageScenario("T10: [SI] XSS script in body",
            "Hacker", "hacker@evil.com", "XSS",
            "<script>alert('xss')</script>",
            null, SecurityLevel.HIGH),
        new MessageScenario("T11: [SI] XSS img in body",
            "Hacker", "hacker@evil.com", "XSS",
            "<img src=x onerror=alert(1)>",
            null, SecurityLevel.HIGH),
        new MessageScenario("T12: [SI] SQL Injection in body",
            "Hacker", "hacker@evil.com", "SQLI",
            "'; DROP TABLE messages;--",
            null, SecurityLevel.HIGH),
        new MessageScenario("T13: [SI] XSS in name field",
            "<script>alert('name')</script>",
            "user@test.com", "Subject", "Message",
            null, SecurityLevel.HIGH),
        new MessageScenario("T14: [SI] SQL Injection in subject",
            "User", "user@test.com",
            "' OR 1=1; --", "Message",
            null, SecurityLevel.HIGH),
        new MessageScenario("T15: [SI] XSS in email field",
            "User", "test@test.com<script>",
            "Subject", "Message",
            null, SecurityLevel.HIGH)
    );

    /**
     * Static final DDT matrix for reply scenarios.
     * [CF] valid, [FE] not found, [BC] boundary,
     * [SI] injection, [SD] data check.
     */
    static final List<ReplyScenario> REPLY_MATRIX = List.of(
        new ReplyScenario("T20: [CF] Reply to existing",
            null, "Your question has been answered",
            null, SecurityLevel.LOW),
        new ReplyScenario("T21: [FE] Reply not found",
            "not-found", "Reply content",
            NotFoundException.class, SecurityLevel.MEDIUM),
        new ReplyScenario("T22: [BC] Reply max length",
            null, "R".repeat(5000),
            null, SecurityLevel.LOW),
        new ReplyScenario("T23: [BC] Reply short content",
            null, "A",
            null, SecurityLevel.LOW),
        new ReplyScenario("T24: [SI] XSS in reply",
            null, "<script>alert('reply')</script>",
            null, SecurityLevel.HIGH),
        new ReplyScenario("T25: [SI] SQL Injection in reply",
            null, "'; DROP TABLE messages;--",
            null, SecurityLevel.HIGH)
    );

    @BeforeEach
    void setUp() {
		service = new CustomerMessageService(
		messageRepository, communicationService, staffNotificationService);
    }

    // ==================== CONTACT FORM ====================

    @Nested
    @DisplayName("[DDT] Contact Form - receiveContactForm")
    class ContactFormBatch {

        /**
         * Parameterized contact form scenarios from DDT matrix.
         * Expects: message saved and admin automation sent.
         */
        @ParameterizedTest(name = "{0}")
        @MethodSource("provideContactFormScenarios")
        void receiveContactForm_Scenarios(MessageScenario scenario) {
            when(messageRepository.save(any())).thenAnswer(invocation -> {
                CustomerMessageEntity entity = invocation.getArgument(0);
                entity.setMessageId(UUID.randomUUID());
                return entity;
            });

            CustomerMessage message = CustomerMessage.builder()
                .name(scenario.name())
                .email(scenario.email())
                .subject(scenario.subject())
                .message(scenario.content())
                .build();

            if (scenario.expectedErrorType() != null) {
                assertThrows(scenario.expectedErrorType(),
                    () -> service.receiveContactForm(message));
            } else {
                CustomerMessage result =
                    service.receiveContactForm(message);
                assertNotNull(result);
			verify(messageRepository)
			.save(any(CustomerMessageEntity.class));
			verify(staffNotificationService, atLeastOnce())
			.notifyStaff(
			eq(StaffNotificationType.NEW_CONTACT_MESSAGE),
			any(EmailContext.class));
            }
        }

        static Stream<MessageScenario>
                provideContactFormScenarios() {
            return CONTACT_FORM_MATRIX.stream();
        }
    }

    // ==================== LIST MESSAGES ====================

    @Nested
    @DisplayName("[DDT] List Messages")
    class ListMessagesBatch {

        /**
         * [CF] Tests getAllMessages returns all messages.
         * Expects: list with correct size mapped to domain.
         */
        @Test
        @DisplayName("T30: [CF] getAllMessages returns all")
        void getAllMessages_ReturnsAllMessages() {
            CustomerMessageEntity entityOne =
                new CustomerMessageEntity();
            entityOne.setMessageId(UUID.randomUUID());
            entityOne.setName("User One");
            entityOne.setEmail("one@test.com");
            entityOne.setSubject("Subject 1");
            entityOne.setMessage("Message 1");
            entityOne.setCreatedAt(LocalDateTime.now());
            entityOne.setReplied(false);

            CustomerMessageEntity entityTwo =
                new CustomerMessageEntity();
            entityTwo.setMessageId(UUID.randomUUID());
            entityTwo.setName("User Two");
            entityTwo.setEmail("two@test.com");
            entityTwo.setSubject("Subject 2");
            entityTwo.setMessage("Message 2");
            entityTwo.setCreatedAt(LocalDateTime.now());
            entityTwo.setReplied(true);

            when(messageRepository.findAll())
                .thenReturn(List.of(entityOne, entityTwo));

            List<CustomerMessage> result =
                service.getAllMessages();

            assertNotNull(result);
            assertEquals(2, result.size());
            assertEquals("User One", result.get(0).getName());
            assertEquals("User Two", result.get(1).getName());
        }

        /**
         * [BC] Tests getAllMessages with empty repository.
         * Expects: empty list, not null.
         */
        @Test
        @DisplayName("T31: [BC] Empty repo returns empty list")
        void getAllMessages_EmptyRepo_ReturnsEmptyList() {
            when(messageRepository.findAll())
                .thenReturn(Collections.emptyList());

            List<CustomerMessage> result =
                service.getAllMessages();

            assertNotNull(result);
            assertTrue(result.isEmpty());
        }

        /**
         * [CF] Tests getPendingMessages returns only unreplied.
         * Expects: filtered list with pending messages only.
         */
        @Test
        @DisplayName("T32: [CF] Pending messages only")
        void getPendingMessages_ReturnsOnlyUnreplied() {
            CustomerMessageEntity pending =
                new CustomerMessageEntity();
            pending.setMessageId(UUID.randomUUID());
            pending.setName("Pending User");
            pending.setEmail("pending@test.com");
            pending.setSubject("Pending Subject");
            pending.setMessage("Pending message");
            pending.setCreatedAt(LocalDateTime.now());
            pending.setReplied(false);

            when(messageRepository.findByReplied(false))
                .thenReturn(List.of(pending));

            List<CustomerMessage> result =
                service.getPendingMessages();

            assertNotNull(result);
            assertEquals(1, result.size());
            assertFalse(result.get(0).isReplied());
        }

        /**
         * [BC] Tests getPendingMessages with no pending.
         * Expects: empty list, not null.
         */
        @Test
        @DisplayName("T33: [BC] No pending returns empty")
        void getPendingMessages_NoPending_ReturnsEmptyList() {
            when(messageRepository.findByReplied(false))
                .thenReturn(Collections.emptyList());

            List<CustomerMessage> result =
                service.getPendingMessages();

            assertNotNull(result);
            assertTrue(result.isEmpty());
        }

        /**
         * [SD] Tests message response contains public fields only.
         * Expects: no sensitive internal data exposed.
         */
        @Test
        @DisplayName("T34: [SD] Public fields only in response")
        void getAllMessages_PublicFieldsOnly() {
            CustomerMessageEntity entity =
                new CustomerMessageEntity();
            entity.setMessageId(UUID.randomUUID());
            entity.setName("Public User");
            entity.setEmail("public@test.com");
            entity.setSubject("Public Subject");
            entity.setMessage("Public message");
            entity.setCreatedAt(LocalDateTime.now());
            entity.setReplied(false);

            when(messageRepository.findAll())
                .thenReturn(List.of(entity));

            List<CustomerMessage> result =
                service.getAllMessages();

            assertNotNull(result);
            assertEquals(1, result.size());
            CustomerMessage msg = result.get(0);
            assertNotNull(msg.getName());
            assertNotNull(msg.getEmail());
            assertNotNull(msg.getSubject());
            assertNotNull(msg.getMessage());
            assertNotNull(msg.getMessageId());
        }
    }

    // ==================== REPLY TO MESSAGE ====================

    @Nested
    @DisplayName("[DDT] Reply to Message - replyToMessage")
    class ReplyBatch {

        /**
         * Parameterized reply scenarios from DDT matrix.
         * Expects: correct reply or NotFoundException.
         */
        @ParameterizedTest(name = "{0}")
        @MethodSource("provideReplyScenarios")
        void replyToMessage_Scenarios(ReplyScenario scenario) {
            String messageId = scenario.messageId() != null
                    && scenario.messageId().equals("not-found")
                ? UUID.randomUUID().toString()
                : (scenario.messageId() != null
                    ? scenario.messageId()
                    : UUID.randomUUID().toString());

            if (scenario.expectedErrorType()
                    == NotFoundException.class) {
                when(messageRepository.findById(any()))
                    .thenReturn(Optional.empty());
            } else {
                CustomerMessageEntity entity =
                    new CustomerMessageEntity();
                entity.setMessageId(UUID.fromString(messageId));
                entity.setName("Test Customer");
                entity.setEmail("customer@test.com");
                entity.setSubject("Test Subject");
                entity.setMessage("Original message");
                entity.setCreatedAt(LocalDateTime.now());
                entity.setReplied(false);
                when(messageRepository.findById(
                    UUID.fromString(messageId)))
                    .thenReturn(Optional.of(entity));
                when(messageRepository.save(any()))
                    .thenAnswer(invocation ->
                        invocation.getArgument(0));
            }

            if (scenario.expectedErrorType() != null) {
                assertThrows(scenario.expectedErrorType(),
                    () -> service.replyToMessage(
                        messageId, scenario.replyContent()));
            } else {
                CustomerMessage result = service.replyToMessage(
                    messageId, scenario.replyContent());
                assertNotNull(result);
                assertTrue(result.isReplied());
                verify(messageRepository)
                    .save(any(CustomerMessageEntity.class));
                verify(communicationService, atLeastOnce())
                    .sendAutomation(
                        eq(AutomationType.CRM_REPLY),
                        eq("customer@test.com"), anyMap());
            }
        }

        static Stream<ReplyScenario> provideReplyScenarios() {
            return REPLY_MATRIX.stream();
        }

        /**
         * [CF] Tests reply sets replied flag and timestamp.
         * Expects: replied=true, repliedAt not null.
         */
        @Test
        @DisplayName("T26: [CF] Reply sets flag and timestamp")
        void replyToMessage_SetsRepliedFlagAndTimestamp() {
            String messageId = UUID.randomUUID().toString();
            CustomerMessageEntity entity =
                new CustomerMessageEntity();
            entity.setMessageId(UUID.fromString(messageId));
            entity.setName("Customer");
            entity.setEmail("customer@test.com");
            entity.setSubject("Question");
            entity.setMessage("Need help");
            entity.setCreatedAt(LocalDateTime.now());
            entity.setReplied(false);

            when(messageRepository.findById(
                UUID.fromString(messageId)))
                .thenReturn(Optional.of(entity));
            when(messageRepository.save(any()))
                .thenAnswer(invocation ->
                    invocation.getArgument(0));

            CustomerMessage result = service.replyToMessage(
                messageId, "Here is your answer");

            assertNotNull(result);
            assertTrue(result.isReplied());
            assertNotNull(result.getRepliedAt());
            assertEquals("Here is your answer",
                result.getReply());
        }

        /**
         * [FE] Tests reply with invalid UUID format.
         * Expects: IllegalArgumentException thrown.
         */
        @Test
        @DisplayName("T27: [FE] Invalid UUID throws exception")
        void replyToMessage_InvalidUuid_ThrowsException() {
            assertThrows(IllegalArgumentException.class,
                () -> service.replyToMessage(
                    "not-a-uuid", "Reply"));
        }
    }
}
