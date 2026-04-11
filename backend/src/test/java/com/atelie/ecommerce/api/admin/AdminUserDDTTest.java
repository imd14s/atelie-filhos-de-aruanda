package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.dto.admin.CreateUserDTO;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Stream;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * DDT: Testes Orientados a Dados para Gestão de Usuários (Admin).
 * Segue a skill de Arquiteto de Qualidade com foco em Fronteiras e Resiliência (CP-0.4).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class AdminUserDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JpaUserRepository userRepository;

    @Autowired
    private com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository orderRepository;

    @Autowired
    private com.atelie.ecommerce.infrastructure.persistence.affiliate.repository.JpaAffiliateRepository affiliateRepository;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
        affiliateRepository.deleteAll();
        userRepository.deleteAll();
    }

    /**
     * Matriz de Dados (DDT): Cenários de Criação de Usuário
     */
    private record UserTestScenario(
            String description,
            String name,
            String email,
            String password,
            String role,
            int expectedStatus,
            String expectedErrorPart
    ) {}

    private static Stream<Arguments> userCreationScenarios() {
        return Stream.of(
            // [Caminho Feliz]
            Arguments.of(new UserTestScenario("Sucesso: Admin cria Employee", "João Silva", "joao@atelie.com", "senha123", "EMPLOYEE", 201, null)),
            Arguments.of(new UserTestScenario("Sucesso: Admin cria outro Admin", "Maria Admin", "maria@admin.com", "admin123", "ADMIN", 201, null)),
            
            // [Fronteiras & Validação]
            Arguments.of(new UserTestScenario("Fronteira: Nome muito curto", "", "invalid@email.com", "123", "EMPLOYEE", 422, "name")),
            Arguments.of(new UserTestScenario("Fronteira: Email inválido", "Teste", "not-an-email", "password", "EMPLOYEE", 422, "email")),
            
            // [Falhas de Domínio / Conflitos]
            Arguments.of(new UserTestScenario("Conflito: Email duplicado", "Duplicado", "joao@atelie.com", "senha123", "EMPLOYEE", 409, "E-mail já cadastrado")),
            
            // [Segurança / Resiliência]
            Arguments.of(new UserTestScenario("Segurança: Role inexistente", "Role Invalida", "role@test.com", "password", "HACKER", 422, null))
        );
    }

	@ParameterizedTest(name = "{index} - {0}")
	@MethodSource("userCreationScenarios")
	@WithMockUser(roles = "ADMIN")
	@Transactional
	void createUser_DDT(UserTestScenario scenario) throws Exception {
		// Setup especial para teste de duplicidade
		if (scenario.description().contains("duplicado")) {
            // Garantir que não existe antes de salvar (devido ao BeforeEach, teoricamente está limpo)
			UserEntity duplicateUser = new UserEntity("Original", scenario.email(), "$2a$10$7p2B4s...", "EMPLOYEE");
			userRepository.save(duplicateUser);
            userRepository.flush(); // Garantir que está no banco para o teste de conflito
		}

        CreateUserDTO request = new CreateUserDTO();
        request.setName(scenario.name());
        request.setEmail(scenario.email());
        request.setPassword(scenario.password());
        request.setRole(scenario.role());

        var result = mockMvc.perform(post("/api/admin/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is(scenario.expectedStatus()));

        if (scenario.expectedErrorPart() != null) {
            if (scenario.expectedStatus() == 422 && (scenario.expectedErrorPart().equals("name") || scenario.expectedErrorPart().equals("email"))) {
                result.andExpect(jsonPath("$.errors." + scenario.expectedErrorPart()).exists());
            } else {
                result.andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString(scenario.expectedErrorPart())));
            }
        }
    }
}
