package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.domain.payment.model.TransactionSearchResult;
import com.atelie.ecommerce.infrastructure.config.security.SecurityConfig;
import com.atelie.ecommerce.infrastructure.security.AuthenticationConfig;
import com.atelie.ecommerce.infrastructure.security.CustomUserDetailsService;
import com.atelie.ecommerce.infrastructure.security.TokenProvider;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Testes de integração para AdminPaymentController.
 * Garante fluxos de exceção e autorização RBAC conforme Seção 4 do roadmap.
 */
@WebMvcTest(AdminPaymentController.class)
@Import({SecurityConfig.class, AuthenticationConfig.class, AdminPaymentControllerIntegrationTest.TestConfig.class})
class AdminPaymentControllerIntegrationTest {

    @TestConfiguration
    @EnableMethodSecurity
    static class TestConfig {
        @org.springframework.context.annotation.Bean
        public MeterRegistry meterRegistry() {
            return new SimpleMeterRegistry();
        }
    }

    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private PaymentService paymentService;

    /**
     * Resets the PaymentService mock before each test to prevent stubbing
     * contamination across @Nested test classes sharing the same @MockBean.
     */
    @org.junit.jupiter.api.BeforeEach
    void resetMocks() {
        org.mockito.Mockito.reset(paymentService);
    }

    @MockBean
    private TokenProvider tokenProvider;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    @MockBean
    private PasswordEncoder passwordEncoder;
    
    @Nested
    @DisplayName("RBAC Authorization Tests")
    class AuthorizationTests {
        
        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("T01: [CF] ADMIN deve acessar endpoint")
        void listTransactions_AdminRole_ShouldReturnOk() throws Exception {
            TransactionSearchResult mockResult = TransactionSearchResult.builder()
                .transactions(List.of())
                .total(1)
                .offset(0)
                .limit(20)
                .build();
            
            given(paymentService.listTransactions(anyInt(), anyInt())).willReturn(mockResult);
            
            mockMvc.perform(get("/api/admin/payments")
                    .param("page", "0")
                    .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.offset").value(0))
                .andExpect(jsonPath("$.limit").value(20));
            
            verify(paymentService).listTransactions(0, 20);
        }
        
        @Test
        @WithMockUser(roles = "EMPLOYEE")
        @DisplayName("T02: [BC] EMPLOYEE não deve acessar endpoint")
        void listTransactions_EmployeeRole_ShouldReturnForbidden() throws Exception {
            mockMvc.perform(get("/api/admin/payments"))
                .andExpect(status().isForbidden());
        }
        
        @Test
        @WithMockUser(roles = "CUSTOMER")
        @DisplayName("T03: [BC] CUSTOMER não deve acessar endpoint")
        void listTransactions_CustomerRole_ShouldReturnForbidden() throws Exception {
            mockMvc.perform(get("/api/admin/payments"))
                .andExpect(status().isForbidden());
        }
        
        @Test
        @WithMockUser
        @DisplayName("T04: [BC] Usuário sem role específica não deve acessar")
        void listTransactions_NoRole_ShouldReturnForbidden() throws Exception {
            mockMvc.perform(get("/api/admin/payments"))
                .andExpect(status().isForbidden());
        }
        
        @Test
        @DisplayName("T05: [BC] Usuário não autenticado não deve acessar")
        void listTransactions_Unauthenticated_ShouldReturnUnauthorized() throws Exception {
            mockMvc.perform(get("/api/admin/payments"))
                .andExpect(status().isUnauthorized());
        }
    }
    
    @Nested
    @DisplayName("Validation and Exception Flow Tests")
    class ValidationTests {
        
        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("T06: [CF] Validação de parâmetros válidos")
        void listTransactions_ValidParameters_ShouldReturnOk() throws Exception {
            TransactionSearchResult mockResult = TransactionSearchResult.builder()
                .transactions(List.of())
                .total(10)
                .offset(0)
                .limit(50)
                .build();
            
            given(paymentService.listTransactions(0, 50)).willReturn(mockResult);
            
            mockMvc.perform(get("/api/admin/payments")
                    .param("page", "0")
                    .param("size", "50"))
                .andExpect(status().isOk());
            
            verify(paymentService).listTransactions(0, 50);
        }
        
        @ParameterizedTest(name = "{0}")
        @MethodSource("provideInvalidParameters")
        @WithMockUser(roles = "ADMIN")
        @DisplayName("T07-T09: [BC] Validação de parâmetros inválidos")
        void listTransactions_InvalidParameters_ShouldHandleErrors(ParameterScenario scenario) throws Exception {
            mockMvc.perform(get("/api/admin/payments")
                    .param("page", scenario.page())
                    .param("size", scenario.size()))
                .andExpect(scenario.expectedStatus());
        }
        
        static Stream<ParameterScenario> provideInvalidParameters() {
            return Stream.of(
                new ParameterScenario("T07: [BC] Página negativa", "-1", "20", status().isBadRequest()),
                new ParameterScenario("T08: [BC] Tamanho zero", "0", "0", status().isBadRequest()),
                new ParameterScenario("T09: [BC] Tamanho muito grande", "0", "101", status().isBadRequest())
            );
        }
        
        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("T10: [BC] Exceção do serviço deve propagar com status apropriado")
        void listTransactions_ServiceThrowsException_ShouldReturnServerError() throws Exception {
            given(paymentService.listTransactions(anyInt(), anyInt()))
                .willThrow(new RuntimeException("Erro interno"));
            
            mockMvc.perform(get("/api/admin/payments"))
                .andExpect(status().is5xxServerError());
        }
        
        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("T11: [CF] Paginação vazia retorna resultado vazio")
        void listTransactions_EmptyResult_ShouldReturnEmpty() throws Exception {
            TransactionSearchResult mockResult = TransactionSearchResult.builder()
                .transactions(List.of())
                .total(0)
                .offset(0)
                .limit(20)
                .build();
            
            given(paymentService.listTransactions(anyInt(), anyInt())).willReturn(mockResult);
            
            mockMvc.perform(get("/api/admin/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.transactions").isArray())
                .andExpect(jsonPath("$.transactions").isEmpty());
        }
    }
    
    record ParameterScenario(String description, String page, String size, 
                             org.springframework.test.web.servlet.ResultMatcher expectedStatus) {}
}