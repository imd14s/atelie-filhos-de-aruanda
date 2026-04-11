package com.atelie.ecommerce.api.auth;

import com.atelie.ecommerce.application.dto.auth.LoginRequest;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Stream;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 🕵️ Matriz de Regras de Papéis e Fronteiras (RBAC & App-ID)
 * 
 * Validação da separação estrita entre o Ecossistema de Cliente (Store)
 * e o Ecossistema Administrativo (Dashboard).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class RoleRulesIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JpaUserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository orderRepository;

    @Autowired
    private com.atelie.ecommerce.infrastructure.persistence.affiliate.repository.JpaAffiliateRepository affiliateRepository;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
        affiliateRepository.deleteAll();
        userRepository.deleteAll();
        
        // Setup inicial de usuários para os testes de login
        createUser("client@example.com", "CUSTOMER");
        createUser("admin@example.com", "ADMIN");
        createUser("emp@example.com", "EMPLOYEE");
    }

    private void createUser(String email, String role) {
        UserEntity user = new UserEntity("Test " + role, email, passwordEncoder.encode("pass123"), role);
        user.setEmailVerified(true);
        user.setActive(true);
        userRepository.save(user);
    }

    @DisplayName("DDT: Login Cruzado entre Aplicações (Store vs Dashboard)")
    @ParameterizedTest(name = "{0}: Login de {1} no app {2} espera {3}")
    @MethodSource("provideCrossAppLoginScenarios")
    void crossAppLogin_DDT(String scenario, String email, String appId, int expectedStatus) throws Exception {
        LoginRequest request = new LoginRequest(email, "pass123");

        mockMvc.perform(post("/api/auth/login")
                .header("X-App-ID", appId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .with(csrf()))
                .andExpect(status().is(expectedStatus));
    }

    private static Stream<Arguments> provideCrossAppLoginScenarios() {
        return Stream.of(
            Arguments.of("SA-ClienteNaLoja", "client@example.com", "store", 200),
            Arguments.of("SA-ClienteNoDash", "client@example.com", "dashboard", 403),
            Arguments.of("SA-AdminNaLoja", "admin@example.com", "store", 403),
            Arguments.of("SA-AdminNoDash", "admin@example.com", "dashboard", 200),
            Arguments.of("SA-FuncNoDash", "emp@example.com", "dashboard", 200),
            Arguments.of("SA-FuncNaLoja", "emp@example.com", "store", 403)
        );
    }

    @DisplayName("DDT: Ações Administrativas de Gestão de Equipe")
    @ParameterizedTest(name = "{0}: Role {1} criando usuário espera {2}")
    @MethodSource("provideAdminActionScenarios")
    void adminActions_DDT(String scenario, String role, String emailToCreate, int expectedStatus) throws Exception {
        com.atelie.ecommerce.application.dto.admin.CreateUserDTO request = new com.atelie.ecommerce.application.dto.admin.CreateUserDTO();
        request.setName("New User");
        request.setEmail(emailToCreate);
        request.setPassword("pass123");
        request.setRole("EMPLOYEE");

        var mvcRequest = post("/api/admin/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .with(csrf());

        if (!"ANONYMOUS".equals(role)) {
            mvcRequest.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("admin").roles(role));
        }

        mockMvc.perform(mvcRequest)
                .andExpect(status().is(expectedStatus));
    }

    private static Stream<Arguments> provideAdminActionScenarios() {
        return Stream.of(
            Arguments.of("CF-AdminCriaNovo", "ADMIN", "new_emp@test.com", 201),
            Arguments.of("FE-FuncCriaNovo", "EMPLOYEE", "new_emp2@test.com", 403),
            Arguments.of("FE-ClienteCriaNovo", "CUSTOMER", "new_emp3@test.com", 403),
            Arguments.of("SA-AdminCriaDuplicadoCliente", "ADMIN", "client@example.com", 409),
            Arguments.of("SI-AnonimoCria", "ANONYMOUS", "new_emp4@test.com", 401)
        );
    }
}
