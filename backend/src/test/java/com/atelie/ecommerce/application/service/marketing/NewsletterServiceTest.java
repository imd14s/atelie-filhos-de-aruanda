package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.gateway.NewsletterGateway;
import com.atelie.ecommerce.domain.marketing.model.NewsletterSubscriber;
import com.atelie.ecommerce.domain.auth.gateway.UserGateway;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.domain.marketing.dto.EmailContext;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NewsletterServiceTest {

    @Mock
    private NewsletterGateway newsletterGateway;

    @Mock
    private CommunicationService communicationService;

    @Mock
    private AuditService auditService;

    @Mock
    private UserGateway userGateway;

    @InjectMocks
    private NewsletterService newsletterService;

    @Mock
    private UserPrincipal principal;

    private static final String EMAIL = "test@example.com";
    private static final String TOKEN = "token-123";
    private static final UUID SUBSCRIBER_ID = UUID.randomUUID();

    record SubscribeTestCase(
            String description,
            boolean userExists,
            boolean subscriberExists,
            boolean automationError
    ) {}

    @ParameterizedTest(name = "{0}")
    @MethodSource("subscribeScenarios")
    void subscribe_Ddt(SubscribeTestCase testCase) {
        User user = null;
        if (testCase.userExists) {
            user = new User();
            user.setName("Test User");
            user.setSubscribedNewsletter(false);
            user.setEmailVerified(true);
            when(userGateway.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        } else {
            when(userGateway.findByEmail(EMAIL)).thenReturn(Optional.empty());
        }

        NewsletterSubscriber subscriber = null;
        if (testCase.subscriberExists) {
            subscriber = NewsletterSubscriber.builder().email(EMAIL).active(false).build();
            when(newsletterGateway.findByEmail(EMAIL)).thenReturn(Optional.of(subscriber));
        } else {
            when(newsletterGateway.findByEmail(EMAIL)).thenReturn(Optional.empty());
        }

        if (testCase.automationError) {
            lenient().doThrow(new RuntimeException("API error")).when(communicationService)
                .sendAutomation(any(AutomationType.class), anyString(), any(EmailContext.class));
        }

        assertDoesNotThrow(() -> newsletterService.subscribe(EMAIL));
        
        if (testCase.subscriberExists) {
            assertTrue(subscriber.getActive());
            verify(newsletterGateway).save(subscriber);
        } else {
            ArgumentCaptor<NewsletterSubscriber> captor = ArgumentCaptor.forClass(NewsletterSubscriber.class);
            verify(newsletterGateway).save(captor.capture());
            assertTrue(captor.getValue().getActive());
        }

        if (testCase.userExists) {
            assertTrue(user.getSubscribedNewsletter());
            verify(userGateway).save(user);
        }
    }

    static Stream<Arguments> subscribeScenarios() {
        return Stream.of(
                Arguments.of(new SubscribeTestCase("Novo Usuário e Novo Inscrito", false, false, false)),
                Arguments.of(new SubscribeTestCase("Usuário Existe e Inscrito Existe", true, true, false)),
                Arguments.of(new SubscribeTestCase("Erro de Automação", true, false, true))
        );
    }

    record TokenTestCase(
            String description,
            boolean exists,
            Boolean alreadyVerified,
            Boolean alreadyActive,
            String expectedMessage,
            Class<? extends Throwable> expectedException
    ) {}

    @ParameterizedTest(name = "{0}")
    @MethodSource("tokenScenarios")
    void verify_Ddt(TokenTestCase testCase) {
        NewsletterSubscriber subscriber = new NewsletterSubscriber();
        subscriber.setEmailVerified(testCase.alreadyVerified);
        subscriber.setActive(testCase.alreadyActive != null ? testCase.alreadyActive : false);

        if (!testCase.exists) {
            when(newsletterGateway.findByVerificationToken(TOKEN)).thenReturn(Optional.empty());
            assertThrows(testCase.expectedException, () -> newsletterService.verify(TOKEN));
        } else {
            when(newsletterGateway.findByVerificationToken(TOKEN)).thenReturn(Optional.of(subscriber));
            String result = newsletterService.verify(TOKEN);
            assertEquals(testCase.expectedMessage, result);
            if (testCase.expectedMessage.contains("sucesso")) {
                assertTrue(subscriber.getEmailVerified());
                assertTrue(subscriber.getActive());
            }
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("unsubscribeScenarios")
    void unsubscribe_Ddt(TokenTestCase testCase) {
        NewsletterSubscriber subscriber = new NewsletterSubscriber();
        subscriber.setActive(testCase.alreadyActive);

        if (!testCase.exists) {
            when(newsletterGateway.findByVerificationToken(TOKEN)).thenReturn(Optional.empty());
            assertThrows(testCase.expectedException, () -> newsletterService.unsubscribe(TOKEN));
        } else {
            when(newsletterGateway.findByVerificationToken(TOKEN)).thenReturn(Optional.of(subscriber));
            String result = newsletterService.unsubscribe(TOKEN);
            assertEquals(testCase.expectedMessage, result);
            if (testCase.expectedMessage.contains("sucesso")) {
                assertFalse(subscriber.getActive());
            }
        }
    }

    static Stream<Arguments> tokenScenarios() {
        return Stream.of(
                Arguments.of(new TokenTestCase("Token Inválido", false, null, null, null, NoSuchElementException.class)),
                Arguments.of(new TokenTestCase("Já Verificado", true, true, true, "Email already verified.", null)),
                Arguments.of(new TokenTestCase("Sucesso", true, false, false, "Subscription successfully confirmed!", null))
        );
    }

    static Stream<Arguments> unsubscribeScenarios() {
        return Stream.of(
                Arguments.of(new TokenTestCase("Assinatura não encontrada", false, null, null, null, NoSuchElementException.class)),
                Arguments.of(new TokenTestCase("Já cancelada", true, null, false, "Your subscription was already cancelled.", null)),
                Arguments.of(new TokenTestCase("Cancelado com sucesso", true, null, true, "Subscription successfully cancelled.", null))
        );
    }

    @Test
    @DisplayName("getAllSubscribers")
    void getAllSubscribers_Success() {
        Pageable pageable = mock(Pageable.class);
        Page<NewsletterSubscriber> page = new PageImpl<>(List.of(new NewsletterSubscriber()));
        when(newsletterGateway.findAll(pageable)).thenReturn(page);
        
        Page<NewsletterSubscriber> result = newsletterService.getAllSubscribers(pageable);
        assertFalse(result.isEmpty());
    }

    @Test
    @DisplayName("deleteSubscriber")
    void deleteSubscriber_Ddt() {
        // Not found
        when(newsletterGateway.existsById(SUBSCRIBER_ID)).thenReturn(false);
        assertThrows(NoSuchElementException.class, () -> newsletterService.deleteSubscriber(SUBSCRIBER_ID, principal));

        // Found
        when(newsletterGateway.existsById(SUBSCRIBER_ID)).thenReturn(true);
        newsletterService.deleteSubscriber(SUBSCRIBER_ID, principal);
        verify(newsletterGateway).deleteById(SUBSCRIBER_ID);
        verify(auditService).log(any(AuditAction.class), any(AuditResource.class), any(), any(), any());
    }
}
