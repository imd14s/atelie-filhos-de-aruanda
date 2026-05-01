package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.*;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.domain.auth.gateway.UserGateway;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.marketing.dto.EmailContext;
import com.atelie.ecommerce.domain.marketing.gateway.NewsletterGateway;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.NewsletterSubscriber;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NewsletterServiceDDTTest {

    @Mock
    private NewsletterGateway newsletterGateway;

    @Mock
    private CommunicationService communicationService;

    @Mock
    private AuditService auditService;

    @Mock
    private UserGateway userGateway;

    @Mock
    private UserPrincipal principal;

    @InjectMocks
    private NewsletterService newsletterService;

    record SubscribeTestData(
            String description,
            String email,
            boolean userExists,
            boolean subscriberExists,
            boolean automationError) {
    }

    private void setupSubscribeMocks(SubscribeTestData data) {
        if (data.userExists) {
            User user = User.builder().name("Test User").email(data.email).subscribedNewsletter(false).build();
            when(userGateway.findByEmail(data.email)).thenReturn(Optional.of(user));
        } else {
            when(userGateway.findByEmail(data.email)).thenReturn(Optional.empty());
        }

        if (data.subscriberExists) {
            NewsletterSubscriber existing = NewsletterSubscriber.builder()
                    .email(data.email)
                    .active(false)
                    .emailVerified(true)
                    .verificationToken("existing-token")
                    .build();
            when(newsletterGateway.findByEmail(data.email)).thenReturn(Optional.of(existing));
        } else {
            when(newsletterGateway.findByEmail(data.email)).thenReturn(Optional.empty());
        }

        if (data.automationError) {
            doThrow(new RuntimeException("Automation failed")).when(communicationService)
                    .sendAutomation(any(AutomationType.class), anyString(), any(EmailContext.class));
        }
    }

    @Nested
    @DisplayName("subscribe(String email)")
    class SubscribeTests {

        static Stream<Arguments> subscribeScenarios() {
            String longEmail = "a".repeat(200) + "@example.com";
            return Stream.of(
                    Arguments.of(new SubscribeTestData(
                            "[CF] New subscriber — no user, no existing subscriber",
                            "new@example.com", false, false, false)),
                    Arguments.of(new SubscribeTestData(
                            "[CF] Existing user + existing subscriber — reactivates",
                            "existing@example.com", true, true, false)),
                    Arguments.of(new SubscribeTestData(
                            "[FE] Automation error — subscribe still succeeds",
                            "autoerr@example.com", true, false, true)),
                    Arguments.of(new SubscribeTestData(
                            "[FE] Empty email — still processes (no validation in service)",
                            "", false, false, false)),
                    Arguments.of(new SubscribeTestData(
                            "[SI] XSS in email — passes through as-is",
                            "<script>alert('xss')</script>@evil.com", false, false, false)),
                    Arguments.of(new SubscribeTestData(
                            "[SI] SQL injection in email — passes through as-is",
                            "user'; DROP TABLE subscribers;--@evil.com", false, false, false)),
                    Arguments.of(new SubscribeTestData(
                            "[BC] Long email (200+ chars before @)",
                            longEmail, false, false, false)));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("subscribeScenarios")
        void subscribe_Ddt(SubscribeTestData data) {
            setupSubscribeMocks(data);

            assertDoesNotThrow(() -> newsletterService.subscribe(data.email));

            ArgumentCaptor<NewsletterSubscriber> subscriberCaptor = ArgumentCaptor.forClass(NewsletterSubscriber.class);
            verify(newsletterGateway).save(subscriberCaptor.capture());
            assertTrue(subscriberCaptor.getValue().getActive());

            if (data.userExists) {
                verify(userGateway).save(any(User.class));
            } else {
                verify(userGateway, never()).save(any(User.class));
            }
        }

        @Test
        @DisplayName("[CF] Existing user + new subscriber — user flag updated, new subscriber created")
        void subscribe_existingUserNewSubscriber() {
            String email = "usernew@example.com";
            User user = User.builder().name("User Name").email(email).subscribedNewsletter(false).build();
            when(userGateway.findByEmail(email)).thenReturn(Optional.of(user));
            when(newsletterGateway.findByEmail(email)).thenReturn(Optional.empty());

            newsletterService.subscribe(email);

            assertTrue(user.getSubscribedNewsletter());
            verify(userGateway).save(user);

            ArgumentCaptor<NewsletterSubscriber> subscriberCaptor = ArgumentCaptor.forClass(NewsletterSubscriber.class);
            verify(newsletterGateway).save(subscriberCaptor.capture());
            assertTrue(subscriberCaptor.getValue().getActive());
            assertEquals(email, subscriberCaptor.getValue().getEmail());
            assertTrue(subscriberCaptor.getValue().getEmailVerified());
            assertNotNull(subscriberCaptor.getValue().getVerificationToken());
        }
    }

    @Nested
    @DisplayName("verify(String token)")
    class VerifyTests {

        @Test
        @DisplayName("[CF] Valid token confirms subscription")
        void verify_validToken_confirms() {
            String token = "valid-token";
            NewsletterSubscriber subscriber = NewsletterSubscriber.builder()
                    .email("verify@example.com")
                    .emailVerified(false)
                    .active(false)
                    .verificationToken(token)
                    .build();
            when(newsletterGateway.findByVerificationToken(token)).thenReturn(Optional.of(subscriber));

            String result = newsletterService.verify(token);

            assertEquals("Subscription successfully confirmed!", result);
            assertTrue(subscriber.getEmailVerified());
            assertTrue(subscriber.getActive());

            ArgumentCaptor<NewsletterSubscriber> subscriberCaptor = ArgumentCaptor.forClass(NewsletterSubscriber.class);
            verify(newsletterGateway).save(subscriberCaptor.capture());
        }

        @Test
        @DisplayName("[CF] Already verified — idempotent")
        void verify_alreadyVerified_idempotent() {
            String token = "verified-token";
            NewsletterSubscriber subscriber = NewsletterSubscriber.builder()
                    .email("verified@example.com")
                    .emailVerified(true)
                    .active(true)
                    .verificationToken(token)
                    .build();
            when(newsletterGateway.findByVerificationToken(token)).thenReturn(Optional.of(subscriber));

            String result = newsletterService.verify(token);

            assertEquals("Email already verified.", result);
            verify(newsletterGateway, never()).save(any(NewsletterSubscriber.class));
        }

        @Test
        @DisplayName("[FE] Invalid token throws NoSuchElementException")
        void verify_invalidToken_throws() {
            String token = "invalid-token";
            when(newsletterGateway.findByVerificationToken(token)).thenReturn(Optional.empty());

            assertThrows(NoSuchElementException.class, () -> newsletterService.verify(token));
        }

        @Test
        @DisplayName("[SI] XSS in token — still attempts lookup")
        void verify_xssInToken() {
            String token = "<script>alert('xss')</script>";
            when(newsletterGateway.findByVerificationToken(token)).thenReturn(Optional.empty());

            assertThrows(NoSuchElementException.class, () -> newsletterService.verify(token));
        }
    }

    @Nested
    @DisplayName("unsubscribe(String token)")
    class UnsubscribeTests {

        @Test
        @DisplayName("[CF] Valid token cancels subscription")
        void unsubscribe_validToken_cancels() {
            String token = "active-token";
            NewsletterSubscriber subscriber = NewsletterSubscriber.builder()
                    .email("sub@example.com")
                    .active(true)
                    .verificationToken(token)
                    .build();
            when(newsletterGateway.findByVerificationToken(token)).thenReturn(Optional.of(subscriber));

            String result = newsletterService.unsubscribe(token);

            assertEquals("Subscription successfully cancelled.", result);
            assertFalse(subscriber.getActive());

            ArgumentCaptor<NewsletterSubscriber> subscriberCaptor = ArgumentCaptor.forClass(NewsletterSubscriber.class);
            verify(newsletterGateway).save(subscriberCaptor.capture());
        }

        @Test
        @DisplayName("[CF] Already cancelled — idempotent")
        void unsubscribe_alreadyCancelled_idempotent() {
            String token = "cancelled-token";
            NewsletterSubscriber subscriber = NewsletterSubscriber.builder()
                    .email("cancelled@example.com")
                    .active(false)
                    .verificationToken(token)
                    .build();
            when(newsletterGateway.findByVerificationToken(token)).thenReturn(Optional.of(subscriber));

            String result = newsletterService.unsubscribe(token);

            assertEquals("Your subscription was already cancelled.", result);
            verify(newsletterGateway, never()).save(any(NewsletterSubscriber.class));
        }

        @Test
        @DisplayName("[FE] Invalid token throws NoSuchElementException")
        void unsubscribe_invalidToken_throws() {
            String token = "nonexistent-token";
            when(newsletterGateway.findByVerificationToken(token)).thenReturn(Optional.empty());

            assertThrows(NoSuchElementException.class, () -> newsletterService.unsubscribe(token));
        }
    }

    @Nested
    @DisplayName("deleteSubscriber(UUID, UserPrincipal)")
    class DeleteSubscriberTests {

        @Test
        @DisplayName("[CF] Success with audit log")
        void deleteSubscriber_success_withAudit() {
            UUID id = UUID.randomUUID();
            when(newsletterGateway.existsById(id)).thenReturn(true);

            newsletterService.deleteSubscriber(id, principal);

            verify(newsletterGateway).deleteById(id);
            verify(auditService).log(AuditAction.DELETE, AuditResource.MARKETING, id.toString(),
                    "Inscrito de newsletter removido via painel administrativo", principal);
        }

        @Test
        @DisplayName("[FE] Not found throws NoSuchElementException")
        void deleteSubscriber_notFound_throws() {
            UUID id = UUID.randomUUID();
            when(newsletterGateway.existsById(id)).thenReturn(false);

            assertThrows(NoSuchElementException.class, () -> newsletterService.deleteSubscriber(id, principal));
            verify(newsletterGateway, never()).deleteById(id);
            verify(auditService, never()).log(any(AuditAction.class), any(AuditResource.class), anyString(),
                    anyString(), any(UserPrincipal.class));
        }

        @Test
        @DisplayName("[SD] Audit log always recorded on successful delete")
        void deleteSubscriber_auditAlwaysRecorded() {
            UUID id = UUID.randomUUID();
            when(newsletterGateway.existsById(id)).thenReturn(true);

            newsletterService.deleteSubscriber(id, principal);

            verify(auditService, times(1)).log(
                    eq(AuditAction.DELETE),
                    eq(AuditResource.MARKETING),
                    eq(id.toString()),
                    eq("Inscrito de newsletter removido via painel administrativo"),
                    eq(principal));
        }
    }

    @Nested
    @DisplayName("getAllSubscribers(Pageable)")
    class GetAllSubscribersTests {

        @Test
        @DisplayName("[CF] Pagination returns paged subscribers")
        void getAllSubscribers_pagination() {
            Pageable pageable = PageRequest.of(0, 10);
            NewsletterSubscriber sub1 = NewsletterSubscriber.builder()
                    .email("one@example.com").active(true).emailVerified(true).build();
            NewsletterSubscriber sub2 = NewsletterSubscriber.builder()
                    .email("two@example.com").active(true).emailVerified(true).build();
            Page<NewsletterSubscriber> page = new PageImpl<>(List.of(sub1, sub2), pageable, 2);
            when(newsletterGateway.findAll(pageable)).thenReturn(page);

            Page<NewsletterSubscriber> result = newsletterService.getAllSubscribers(pageable);

            assertEquals(2, result.getContent().size());
            verify(newsletterGateway).findAll(pageable);
        }

        @Test
        @DisplayName("[SD] Returns email data — controller layer enforces access control")
        void getAllSubscribers_returnsEmailData() {
            Pageable pageable = PageRequest.of(0, 10);
            NewsletterSubscriber sub = NewsletterSubscriber.builder()
                    .email("sensitive@example.com")
                    .active(true)
                    .emailVerified(true)
                    .build();
            Page<NewsletterSubscriber> page = new PageImpl<>(List.of(sub), pageable, 1);
            when(newsletterGateway.findAll(pageable)).thenReturn(page);

            Page<NewsletterSubscriber> result = newsletterService.getAllSubscribers(pageable);

            assertEquals("sensitive@example.com", result.getContent().getFirst().getEmail());
        }
    }
}
