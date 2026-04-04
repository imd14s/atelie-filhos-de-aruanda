package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.EmailSignatureRequest;
import com.atelie.ecommerce.application.service.marketing.EmailSignatureService;
import com.atelie.ecommerce.domain.marketing.model.EmailSignature;
import com.atelie.ecommerce.infrastructure.security.CustomUserDetailsService;
import com.atelie.ecommerce.infrastructure.security.TokenProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.atelie.ecommerce.infrastructure.security.JwtAuthenticationFilter;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;

import java.util.Collections;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Testes Data-Driven (DDT) para o EmailSignatureController.
 * Valida fluxos de sucesso, falhas de validação e segurança (CP-6.7).
 */
@WebMvcTest(EmailSignatureController.class)
@Import({com.atelie.ecommerce.infrastructure.config.security.SecurityConfig.class, 
         com.atelie.ecommerce.infrastructure.security.AuthenticationConfig.class})
public class EmailSignatureControllerDDTTest {

    @org.springframework.boot.test.context.TestConfiguration
    @org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
    static class TestConfig {
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmailSignatureService signatureService;

    @MockBean
    private MeterRegistry meterRegistry;

    @MockBean
    private TokenProvider tokenProvider;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    @MockBean
    private PasswordEncoder passwordEncoder;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @ParameterizedTest
    @MethodSource("provideCreateScenarios")
    @DisplayName("DDT: Criação de Assinatura - Diferentes Cenários")
    @WithMockUser(roles = "ADMIN")
    void createSignatureDDT(String name, String ownerName, String email, int expectedStatus) throws Exception {
        EmailSignatureRequest request = new EmailSignatureRequest(
                name, ownerName, "Role", email, "123", "logo", "Store", "url", "motto"
        );

        if (expectedStatus == 201) {
            EmailSignature domain = EmailSignature.builder()
                    .id(UUID.randomUUID())
                    .name(name)
                    .ownerName(ownerName)
                    .email(email)
                    .build();
            when(signatureService.save(any())).thenReturn(domain);
        }

        mockMvc.perform(post("/api/marketing/signatures")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().is(expectedStatus));
    }

    private static Stream<Arguments> provideCreateScenarios() {
        return Stream.of(
            // Sucesso
            Arguments.of("Assinatura 1", "João", "joao@email.com", 201),
            // Falhas de Validação (400)
            Arguments.of("", "João", "joao@email.com", 400), // Nome vazio
            Arguments.of("Assinatura 1", "", "joao@email.com", 400), // Proprietário vazio
            Arguments.of("Assinatura 1", "João", "email-invalido", 400) // E-mail inválido
        );
    }

    @ParameterizedTest
    @MethodSource("provideSecurityScenarios")
    @DisplayName("DDT: Segurança - Acesso por diferentes Perfis")
    void securityDDT(String role, int expectedStatus) throws Exception {
        var builder = get("/api/marketing/signatures").with(csrf());
        
        if (!"ANONYMOUS".equals(role)) {
            builder.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("user").roles(role));
        }

        mockMvc.perform(builder)
                .andDo(print())
                .andExpect(status().is(expectedStatus));
    }

    private static Stream<Arguments> provideSecurityScenarios() {
        return Stream.of(
            Arguments.of("ADMIN", 200),
            Arguments.of("STAFF", 200),
            Arguments.of("CUSTOMER", 403),
            Arguments.of("ANONYMOUS", 401)
        );
    }
}
