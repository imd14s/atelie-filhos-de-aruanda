package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.domain.marketing.model.NewsletterSubscriber;
import com.atelie.ecommerce.domain.marketing.gateway.NewsletterGateway;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailQueueRepository;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailTemplateEntity;
import com.atelie.ecommerce.domain.auth.gateway.UserGateway;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailTemplateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class NewsletterControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NewsletterGateway newsletterGateway;

    @Autowired
    private JpaEmailQueueRepository emailQueueRepository;

    @Autowired
    private JpaEmailTemplateRepository emailTemplateRepository;

    @Autowired
    private UserGateway userGateway;

    @Autowired
    private com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository orderRepository;

    @Autowired
    private com.atelie.ecommerce.infrastructure.persistence.affiliate.repository.JpaAffiliateRepository affiliateRepository;

    @BeforeEach
    void setUp() {
        emailQueueRepository.deleteAll();
        newsletterGateway.deleteAll();
        emailTemplateRepository.deleteAll();
        orderRepository.deleteAll();
        affiliateRepository.deleteAll();
        
        // Use userGateway to cleanup or seed
        userGateway.findAll().forEach(userGateway::delete);

        // Seed a user
        User user = User.builder()
                .email("test@example.com")
                .name("Test User")
                .password("password")
                .role(Role.CUSTOMER)
                .emailVerified(true)
                .active(true)
                .build();
        userGateway.save(user);

        // Seed a template
        EmailTemplateEntity template = new EmailTemplateEntity();
        template.setId(UUID.randomUUID());
        template.setName("Newsletter Confirmation");
        template.setSubject("Bem-vindo!");
        template.setContent("Obrigado por se inscrever, {{name}}!");
        template.setAutomationType(AutomationType.NEWSLETTER_CONFIRM);
        template.setActive(true);
        emailTemplateRepository.save(template);
    }

    @Test
    @org.springframework.security.test.context.support.WithUserDetails("test@example.com")
    void shouldSubscribe_AuthenticatedUser() throws Exception {
        mockMvc.perform(post("/api/newsletter/subscriptions")
                .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message")
                        .value("Assinatura realizada com sucesso! Você receberá nossas novidades por e-mail."));

        Optional<NewsletterSubscriber> subscriber = newsletterGateway.findByEmail("test@example.com");
        assertThat(subscriber).isPresent();
        assertThat(subscriber.get().getActive()).isTrue();

        assertThat(emailQueueRepository.count()).isEqualTo(1);
    }

    @Test
    void shouldReturnUnauthorized_AnonymousUser() throws Exception {
        mockMvc.perform(post("/api/newsletter/subscriptions")
                .with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @org.springframework.boot.test.context.TestConfiguration
    static class TestSecurityConfig {
        @org.springframework.context.annotation.Bean
        @org.springframework.context.annotation.Primary
        public org.springframework.security.core.userdetails.UserDetailsService userDetailsService() {
            return email -> {
                String role = email.contains("admin") ? "ROLE_ADMIN" : "ROLE_CUSTOMER";
                return com.atelie.ecommerce.application.security.UserPrincipal.create(
                        java.util.UUID.randomUUID().toString(),
                        "Test User",
                        email,
                        null,
                        java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority(role)),
                        true
                );
            };
        }
    }
}
