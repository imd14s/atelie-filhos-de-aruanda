package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.marketing.event.EmailCreatedEvent;
import com.atelie.ecommerce.domain.marketing.gateway.EmailQueueGateway;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue.EmailPriority;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue.EmailStatus;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmailQueueServiceDDTTest {

    @Mock
    private EmailQueueGateway emailQueueGateway;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private EmailQueueService emailQueueService;

    private final ArgumentCaptor<EmailCreatedEvent> eventCaptor = ArgumentCaptor.forClass(EmailCreatedEvent.class);

    private EmailQueue buildEmailQueue(UUID id, String recipient, String subject, String content,
                                        EmailPriority priority, EmailStatus status) {
        return EmailQueue.builder()
                .id(id)
                .recipient(recipient)
                .subject(subject)
                .content(content)
                .priority(priority)
                .status(status)
                .campaignId(UUID.randomUUID())
                .scheduledAt(LocalDateTime.now())
                .retryCount(0)
                .build();
    }

    record SaveTestData(String description, String recipient, String subject,
                        EmailPriority priority, EmailStatus status) {}

    static Stream<SaveTestData> saveTestData() {
        return Stream.of(
                new SaveTestData("LOW priority PENDING", "a@b.com", "Sub", EmailPriority.LOW, EmailStatus.PENDING),
                new SaveTestData("MEDIUM priority PROCESSING", "b@b.com", "Sub2", EmailPriority.MEDIUM, EmailStatus.PROCESSING),
                new SaveTestData("HIGH priority SENT", "c@b.com", "Sub3", EmailPriority.HIGH, EmailStatus.SENT),
                new SaveTestData("LOW priority FAILED", "d@b.com", "Sub4", EmailPriority.LOW, EmailStatus.FAILED),
                new SaveTestData("MEDIUM priority CANCELLED", "e@b.com", "Sub5", EmailPriority.MEDIUM, EmailStatus.CANCELLED)
        );
    }

    @Test
    @Tag("CF")
    @DisplayName("[CF] save publishes EmailCreatedEvent")
    void save_publishesEmailCreatedEvent() {
        UUID id = UUID.randomUUID();
        EmailQueue email = buildEmailQueue(id, "test@test.com", "Test Subject", "content",
                EmailPriority.HIGH, EmailStatus.PENDING);
        when(emailQueueGateway.save(any(EmailQueue.class))).thenReturn(email);

        EmailQueue result = emailQueueService.save(email);

        assertNotNull(result);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        EmailCreatedEvent captured = eventCaptor.getValue();
        assertEquals(id, captured.emailId());
        assertEquals(EmailPriority.HIGH, captured.priority());
    }

    @ParameterizedTest(name = "[CF] save with {0}")
    @MethodSource("saveTestData")
    @Tag("CF")
    @DisplayName("[CF] save parameterized with different priorities and statuses")
    void save_parameterized(SaveTestData data) {
        UUID id = UUID.randomUUID();
        EmailQueue email = buildEmailQueue(id, data.recipient(), data.subject(), "content",
                data.priority(), data.status());
        when(emailQueueGateway.save(any(EmailQueue.class))).thenReturn(email);

        EmailQueue result = emailQueueService.save(email);

        assertNotNull(result);
        assertEquals(data.recipient(), result.getRecipient());
        assertEquals(data.subject(), result.getSubject());
        assertEquals(data.priority(), result.getPriority());
        assertEquals(data.status(), result.getStatus());
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertEquals(id, eventCaptor.getValue().emailId());
        assertEquals(data.priority(), eventCaptor.getValue().priority());
    }

    @Test
    @Tag("FI")
    @DisplayName("[FI] save gateway failure propagates")
    void save_gatewayFailurePropagates() {
        EmailQueue email = buildEmailQueue(UUID.randomUUID(), "test@test.com", "Sub", "content",
                EmailPriority.LOW, EmailStatus.PENDING);
        when(emailQueueGateway.save(any(EmailQueue.class))).thenThrow(new RuntimeException("DB down"));

        assertThrows(RuntimeException.class, () -> emailQueueService.save(email));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @Tag("SI")
    @DisplayName("[SI] save with XSS in recipient")
    void save_xssInRecipient() {
        UUID id = UUID.randomUUID();
        String xssRecipient = "<script>alert('xss')</script>@test.com";
        EmailQueue email = buildEmailQueue(id, xssRecipient, "Sub", "content",
                EmailPriority.LOW, EmailStatus.PENDING);
        when(emailQueueGateway.save(any(EmailQueue.class))).thenReturn(email);

        EmailQueue result = emailQueueService.save(email);

        assertEquals(xssRecipient, result.getRecipient());
        verify(eventPublisher).publishEvent(any(EmailCreatedEvent.class));
    }

    @Test
    @Tag("SI")
    @DisplayName("[SI] save with XSS in subject")
    void save_xssInSubject() {
        UUID id = UUID.randomUUID();
        String xssSubject = "<script>alert('xss')</script>";
        EmailQueue email = buildEmailQueue(id, "test@test.com", xssSubject, "content",
                EmailPriority.MEDIUM, EmailStatus.PENDING);
        when(emailQueueGateway.save(any(EmailQueue.class))).thenReturn(email);

        EmailQueue result = emailQueueService.save(email);

        assertEquals(xssSubject, result.getSubject());
        verify(eventPublisher).publishEvent(any(EmailCreatedEvent.class));
    }

    @Test
    @Tag("SD")
    @DisplayName("[SD] save persists raw content")
    void save_rawContentPersisted() {
        UUID id = UUID.randomUUID();
        String rawContent = "<html><body onclick='steal()'>secret</body></html>";
        EmailQueue email = buildEmailQueue(id, "test@test.com", "Sub", rawContent,
                EmailPriority.HIGH, EmailStatus.PENDING);
        when(emailQueueGateway.save(any(EmailQueue.class))).thenReturn(email);

        EmailQueue result = emailQueueService.save(email);

        assertEquals(rawContent, result.getContent());
    }

    @Test
    @Tag("CF")
    @DisplayName("[CF] retry resets failed email to PENDING")
    void retry_resetsFailedEmailToPending() {
        UUID id = UUID.randomUUID();
        EmailQueue failedEmail = buildEmailQueue(id, "test@test.com", "Sub", "content",
                EmailPriority.HIGH, EmailStatus.FAILED);
        failedEmail.setRetryCount(3);
        failedEmail.setLastError("Connection timeout");

        when(emailQueueGateway.findById(id)).thenReturn(Optional.of(failedEmail));
        when(emailQueueGateway.save(any(EmailQueue.class))).thenAnswer(invocation -> invocation.getArgument(0));

        EmailQueue result = emailQueueService.retry(id);

        assertNotNull(result);
        assertEquals(EmailStatus.PENDING, result.getStatus());
        assertEquals(0, result.getRetryCount());
        assertNull(result.getLastError());
        assertNotNull(result.getScheduledAt());
    }

    @Test
    @Tag("FE")
    @DisplayName("[FE] retry returns null for nonexistent ID")
    void retry_returnsNullForNonexistent() {
        UUID id = UUID.randomUUID();
        when(emailQueueGateway.findById(id)).thenReturn(Optional.empty());

        EmailQueue result = emailQueueService.retry(id);

        assertNull(result);
        verify(emailQueueGateway, never()).save(any());
    }

    @Test
    @Tag("CF")
    @DisplayName("[CF] retry PENDING email still resets")
    void retry_pendingEmailStillResets() {
        UUID id = UUID.randomUUID();
        EmailQueue pendingEmail = buildEmailQueue(id, "test@test.com", "Sub", "content",
                EmailPriority.MEDIUM, EmailStatus.PENDING);
        pendingEmail.setRetryCount(2);
        pendingEmail.setLastError("old error");

        when(emailQueueGateway.findById(id)).thenReturn(Optional.of(pendingEmail));
        when(emailQueueGateway.save(any(EmailQueue.class))).thenAnswer(invocation -> invocation.getArgument(0));

        EmailQueue result = emailQueueService.retry(id);

        assertNotNull(result);
        assertEquals(EmailStatus.PENDING, result.getStatus());
        assertEquals(0, result.getRetryCount());
        assertNull(result.getLastError());
    }

    @Test
    @Tag("FI")
    @DisplayName("[FI] retry gateway save failure")
    void retry_gatewaySaveFailure() {
        UUID id = UUID.randomUUID();
        EmailQueue email = buildEmailQueue(id, "test@test.com", "Sub", "content",
                EmailPriority.HIGH, EmailStatus.FAILED);
        when(emailQueueGateway.findById(id)).thenReturn(Optional.of(email));
        when(emailQueueGateway.save(any(EmailQueue.class))).thenThrow(new RuntimeException("DB error"));

        assertThrows(RuntimeException.class, () -> emailQueueService.retry(id));
    }

    @Test
    @Tag("CF")
    @DisplayName("[CF] delete returns true for existing email")
    void delete_returnsTrueForExisting() {
        UUID id = UUID.randomUUID();
        when(emailQueueGateway.existsById(id)).thenReturn(true);

        boolean result = emailQueueService.delete(id);

        assertTrue(result);
        verify(emailQueueGateway).deleteById(id);
    }

    @Test
    @Tag("FE")
    @DisplayName("[FE] delete returns false for nonexistent email")
    void delete_returnsFalseForNonexistent() {
        UUID id = UUID.randomUUID();
        when(emailQueueGateway.existsById(id)).thenReturn(false);

        boolean result = emailQueueService.delete(id);

        assertFalse(result);
        verify(emailQueueGateway, never()).deleteById(any());
    }

    @Test
    @Tag("CF")
    @DisplayName("[CF] retryAllFailed resets all failed emails")
    void retryAllFailed_resetsAllFailed() {
        EmailQueue failed1 = buildEmailQueue(UUID.randomUUID(), "a@test.com", "S1", "c1",
                EmailPriority.HIGH, EmailStatus.FAILED);
        failed1.setRetryCount(5);
        failed1.setLastError("err1");
        EmailQueue failed2 = buildEmailQueue(UUID.randomUUID(), "b@test.com", "S2", "c2",
                EmailPriority.LOW, EmailStatus.FAILED);
        failed2.setRetryCount(2);
        failed2.setLastError("err2");

        when(emailQueueGateway.findByStatus(EmailStatus.FAILED)).thenReturn(List.of(failed1, failed2));

        emailQueueService.retryAllFailed();

        assertEquals(EmailStatus.PENDING, failed1.getStatus());
        assertEquals(0, failed1.getRetryCount());
        assertNull(failed1.getLastError());
        assertNotNull(failed1.getScheduledAt());
        assertEquals(EmailStatus.PENDING, failed2.getStatus());
        assertEquals(0, failed2.getRetryCount());
        assertNull(failed2.getLastError());
        assertNotNull(failed2.getScheduledAt());
        verify(emailQueueGateway).saveAll(List.of(failed1, failed2));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @Tag("BC")
    @DisplayName("[BC] retryAllFailed with no failed emails")
    void retryAllFailed_noFailedEmails() {
        when(emailQueueGateway.findByStatus(EmailStatus.FAILED)).thenReturn(Collections.emptyList());

        emailQueueService.retryAllFailed();

        verify(emailQueueGateway).saveAll(Collections.emptyList());
    }

    @Test
    @Tag("FI")
    @DisplayName("[FI] retryAllFailed gateway saveAll failure")
    void retryAllFailed_gatewaySaveAllFailure() {
        EmailQueue failedEmail = buildEmailQueue(UUID.randomUUID(), "a@test.com", "S", "c",
                EmailPriority.HIGH, EmailStatus.FAILED);
        when(emailQueueGateway.findByStatus(EmailStatus.FAILED)).thenReturn(List.of(failedEmail));
        doThrow(new RuntimeException("DB error")).when(emailQueueGateway).saveAll(anyList());

        assertThrows(RuntimeException.class, () -> emailQueueService.retryAllFailed());
    }

    @Test
    @Tag("CF")
    @DisplayName("[CF] listAll returns paginated results")
    void listAll_pagination() {
        Pageable pageable = PageRequest.of(0, 10);
        EmailQueue email = buildEmailQueue(UUID.randomUUID(), "test@test.com", "Sub", "content",
                EmailPriority.MEDIUM, EmailStatus.PENDING);
        Page<EmailQueue> page = new PageImpl<>(List.of(email), pageable, 1);
        when(emailQueueGateway.findAll(pageable)).thenReturn(page);

        Page<EmailQueue> result = emailQueueService.listAll(pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());
    }

    @Test
    @Tag("SD")
    @DisplayName("[SD] listAll returns recipient data")
    void listAll_returnsRecipientData() {
        Pageable pageable = PageRequest.of(0, 10);
        String recipient = "sensitive@test.com";
        EmailQueue email = buildEmailQueue(UUID.randomUUID(), recipient, "Sub", "content",
                EmailPriority.LOW, EmailStatus.PENDING);
        Page<EmailQueue> page = new PageImpl<>(List.of(email), pageable, 1);
        when(emailQueueGateway.findAll(pageable)).thenReturn(page);

        Page<EmailQueue> result = emailQueueService.listAll(pageable);

        assertEquals(recipient, result.getContent().get(0).getRecipient());
    }

    @Test
    @Tag("CF")
    @DisplayName("[CF] findByCampaignIdAndStatus returns matching emails")
    void findByCampaignIdAndStatus_returnsMatching() {
        UUID campaignId = UUID.randomUUID();
        EmailQueue email = buildEmailQueue(UUID.randomUUID(), "test@test.com", "Sub", "content",
                EmailPriority.HIGH, EmailStatus.SENT);
        when(emailQueueGateway.findByCampaignIdAndStatus(campaignId, EmailStatus.SENT))
                .thenReturn(List.of(email));

        List<EmailQueue> result = emailQueueService.findByCampaignIdAndStatus(campaignId, EmailStatus.SENT);

        assertEquals(1, result.size());
        assertEquals(email, result.get(0));
    }

    @Test
    @Tag("FE")
    @DisplayName("[FE] findByCampaignIdAndStatus returns empty for no match")
    void findByCampaignIdAndStatus_returnsEmptyForNoMatch() {
        UUID campaignId = UUID.randomUUID();
        when(emailQueueGateway.findByCampaignIdAndStatus(campaignId, EmailStatus.FAILED))
                .thenReturn(Collections.emptyList());

        List<EmailQueue> result = emailQueueService.findByCampaignIdAndStatus(campaignId, EmailStatus.FAILED);

        assertTrue(result.isEmpty());
    }

    @Test
    @Tag("CF")
    @DisplayName("[CF] deleteAll deletes specified emails")
    void deleteAll_deletesSpecifiedEmails() {
        EmailQueue email1 = buildEmailQueue(UUID.randomUUID(), "a@test.com", "S1", "c1",
                EmailPriority.LOW, EmailStatus.CANCELLED);
        EmailQueue email2 = buildEmailQueue(UUID.randomUUID(), "b@test.com", "S2", "c2",
                EmailPriority.MEDIUM, EmailStatus.CANCELLED);
        List<EmailQueue> emails = List.of(email1, email2);

        emailQueueService.deleteAll(emails);

        verify(emailQueueGateway).deleteAll(emails);
    }

    @Test
    @Tag("BC")
    @DisplayName("[BC] deleteAll with empty list delegates to gateway")
    void deleteAll_emptyList() {
        emailQueueService.deleteAll(Collections.emptyList());

        verify(emailQueueGateway).deleteAll(Collections.emptyList());
    }

    @Test
    @Tag("CF")
    @DisplayName("[CF] countByStatusAndSentAtAfter returns count")
    void countByStatusAndSentAtAfter_returnsCount() {
        LocalDateTime startOfDay = LocalDateTime.of(2025, 1, 1, 0, 0);
        when(emailQueueGateway.countByStatusAndSentAtAfter(EmailStatus.SENT, startOfDay)).thenReturn(42L);

        long result = emailQueueService.countByStatusAndSentAtAfter(EmailStatus.SENT, startOfDay);

        assertEquals(42L, result);
    }

    @Test
    @Tag("CF")
    @DisplayName("[CF] findPendingEmails returns matching emails")
    void findPendingEmails_returnsMatching() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime threshold = now.minusHours(1);
        EmailQueue email = buildEmailQueue(UUID.randomUUID(), "test@test.com", "Sub", "content",
                EmailPriority.HIGH, EmailStatus.PENDING);
        when(emailQueueGateway.findPendingEmails(now, threshold)).thenReturn(List.of(email));

        List<EmailQueue> result = emailQueueService.findPendingEmails(now, threshold);

        assertEquals(1, result.size());
    }

    @Test
    @Tag("BC")
    @DisplayName("[BC] findPendingEmails returns empty for no match")
    void findPendingEmails_returnsEmptyForNoMatch() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime threshold = now.minusHours(1);
        when(emailQueueGateway.findPendingEmails(now, threshold)).thenReturn(Collections.emptyList());

        List<EmailQueue> result = emailQueueService.findPendingEmails(now, threshold);

        assertTrue(result.isEmpty());
    }

    @Test
    @Tag("CF")
    @DisplayName("[CF] countByCampaignIdAndStatus returns count")
    void countByCampaignIdAndStatus_returnsCount() {
        UUID campaignId = UUID.randomUUID();
        when(emailQueueGateway.countByCampaignIdAndStatus(campaignId, EmailStatus.SENT)).thenReturn(10L);

        long result = emailQueueService.countByCampaignIdAndStatus(campaignId, EmailStatus.SENT);

        assertEquals(10L, result);
    }
}
