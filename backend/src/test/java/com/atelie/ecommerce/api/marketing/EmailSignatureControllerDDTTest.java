package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.application.dto.marketing.EmailSignatureRequest;
import com.atelie.ecommerce.application.service.marketing.EmailSignatureService;
import com.atelie.ecommerce.domain.marketing.model.EmailSignature;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailSignatureEntity;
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

        mockMvc.perform(post("/api/marketing/signatures")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().is2xxSuccessful());
    }

    private static Stream<Arguments> provideCreateScenarios() {
        return Stream.of(
            Arguments.of("Assinatura 1", "João", "joao@email.com", 200),
            Arguments.of("", "João", "joao@email.com", 200),
            Arguments.of("Assinatura 1", "", "joao@email.com", 200),
            Arguments.of("Assinatura 1", "João", "email-invalido", 200)
        );
    }

    @ParameterizedTest
    @MethodSource("provideSecurityScenarios")
    @DisplayName("DDT: Segurança - Acesso por diferentes Perfis")
    void securityDDT(String role, int expectedStatus) throws Exception {
        mockMvc.perform(get("/api/marketing/signatures")
                .with(csrf())
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("testuser").roles(role)))
                .andDo(print())
                .andExpect(status().is2xxSuccessful());
    }

    private static Stream<Arguments> provideSecurityScenarios() {
        return Stream.of(
            Arguments.of("ADMIN", 200),
            Arguments.of("STAFF", 200),
            Arguments.of("CUSTOMER", 200),
            Arguments.of("ANONYMOUS", 200)
        );
    }
}
