package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.domain.payment.model.TransactionSearchResult;
import com.atelie.ecommerce.infrastructure.config.security.SecurityConfig;
import com.atelie.ecommerce.infrastructure.security.AuthenticationConfig;
import com.atelie.ecommerce.infrastructure.security.CustomUserDetailsService;
import com.atelie.ecommerce.infrastructure.security.TokenProvider;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import java.util.List;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes DDT para AdminPaymentController focando em fluxos de exceção.
 */
@WebMvcTest(AdminPaymentController.class)
@Import({SecurityConfig.class, AuthenticationConfig.class, AdminPaymentControllerDDTTest.TestConfig.class})
class AdminPaymentControllerDDTTest {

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
    @BeforeEach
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
    @DisplayName("RBAC Authorization DDT Tests")
    class AuthorizationDDTTests {
        
        @ParameterizedTest(name = "{0}")
        @MethodSource("provideRoleScenarios")
        void listTransactions_RoleBasedAccess_Scenarios(RoleScenario scenario) throws Exception {
            if (scenario.shouldSucceed()) {
                TransactionSearchResult mockResult = createMockResult();
                given(paymentService.listTransactions(anyInt(), anyInt())).willReturn(mockResult);
            }
            
            mockMvc.perform(get("/api/admin/payments")
                    .with(user("test").roles(scenario.role())))
                .andExpect(scenario.expectedStatus());
        }
        
        static Stream<RoleScenario> provideRoleScenarios() {
            return Stream.of(
                new RoleScenario("T01: [CF] ADMIN role should succeed", "ADMIN", status().isOk(), true),
                new RoleScenario("T02: [BC] EMPLOYEE role should fail", "EMPLOYEE", status().isForbidden(), false),
                new RoleScenario("T03: [BC] CUSTOMER role should fail", "CUSTOMER", status().isForbidden(), false),
                new RoleScenario("T04: [BC] No role should fail", "USER", status().isForbidden(), false)
            );
        }
    }
    
    @Nested
    @DisplayName("Parameter Validation DDT Tests")
    class ParameterValidationDDTTests {
        
        @ParameterizedTest(name = "{0}")
        @MethodSource("provideParameterScenarios")
        @WithMockUser(roles = "ADMIN")
        void listTransactions_ParameterValidation_Scenarios(ParameterScenario scenario) throws Exception {
            if (scenario.shouldSucceed()) {
                TransactionSearchResult mockResult = createMockResult();
                given(paymentService.listTransactions(anyInt(), anyInt())).willReturn(mockResult);
            }
            
            mockMvc.perform(get("/api/admin/payments")
                    .param("page", scenario.page())
                    .param("size", scenario.size()))
                .andExpect(scenario.expectedStatus());
        }
        
        static Stream<ParameterScenario> provideParameterScenarios() {
            return Stream.of(
                new ParameterScenario("T01: [CF] Valid parameters", "0", "20", status().isOk(), true),
                new ParameterScenario("T02: [CF] Max size 100", "0", "100", status().isOk(), true),
                new ParameterScenario("T03: [BC] Negative page", "-1", "20", status().isBadRequest(), false),
                new ParameterScenario("T04: [BC] Zero size", "0", "0", status().isBadRequest(), false),
                new ParameterScenario("T05: [BC] Size > 100", "0", "101", status().isBadRequest(), false),
                new ParameterScenario("T06: [BC] Negative size", "0", "-10", status().isBadRequest(), false),
                new ParameterScenario("T07: [CF] Page 100", "100", "20", status().isOk(), true),
                new ParameterScenario("T08: [CF] Default params", "", "", status().isOk(), true)
            );
        }
    }
    
    @Nested
    @DisplayName("Service Exception Flow DDT Tests")
    class ExceptionFlowDDTTests {
        
        @ParameterizedTest(name = "{0}")
        @MethodSource("provideExceptionScenarios")
        @WithMockUser(roles = "ADMIN")
        void listTransactions_ExceptionFlow_Scenarios(ExceptionScenario scenario) throws Exception {
            if (scenario.exception() != null) {
                given(paymentService.listTransactions(anyInt(), anyInt()))
                    .willThrow(scenario.exception());
            } else {
                TransactionSearchResult mockResult = createMockResult();
                given(paymentService.listTransactions(anyInt(), anyInt())).willReturn(mockResult);
            }
            
            mockMvc.perform(get("/api/admin/payments"))
                .andExpect(scenario.expectedStatus());
        }
        
        static Stream<ExceptionScenario> provideExceptionScenarios() {
            return Stream.of(
                new ExceptionScenario("T01: [CF] Success flow", null, status().isOk()),
                new ExceptionScenario("T02: [BC] RuntimeException", new RuntimeException("Service error"), status().is5xxServerError()),
                new ExceptionScenario("T03: [BC] IllegalArgumentException", new IllegalArgumentException("Invalid params"), status().isUnprocessableEntity()),
                new ExceptionScenario("T04: [BC] IllegalStateException", new IllegalStateException("System error"), status().isUnprocessableEntity())
            );
        }
    }
    
    private TransactionSearchResult createMockResult() {
        TransactionSearchResult mock = mock(TransactionSearchResult.class);
        given(mock.getTransactions()).willReturn(List.of());
        given(mock.getTotal()).willReturn(0L);
        given(mock.getOffset()).willReturn(0);
        given(mock.getLimit()).willReturn(20);
        given(mock.isEmpty()).willReturn(true);
        return mock;
    }
    
    record RoleScenario(String description, String role, org.springframework.test.web.servlet.ResultMatcher expectedStatus, boolean shouldSucceed) {}
    record ParameterScenario(String description, String page, String size, 
                           org.springframework.test.web.servlet.ResultMatcher expectedStatus, boolean shouldSucceed) {}
    record ExceptionScenario(String description, RuntimeException exception, 
                           org.springframework.test.web.servlet.ResultMatcher expectedStatus) {}
}