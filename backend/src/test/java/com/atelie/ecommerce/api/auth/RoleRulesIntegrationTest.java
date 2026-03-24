package com.atelie.ecommerce.api.auth;

import com.atelie.ecommerce.api.auth.dto.LoginRequest;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        
        // Criar um Cliente
        UserEntity customer = new UserEntity("Client", "client@example.com", passwordEncoder.encode("pass123"), "CUSTOMER");
        customer.setEmailVerified(true);
        customer.setActive(true);
        userRepository.save(customer);

        // Criar um Admin
        UserEntity admin = new UserEntity("Admin", "admin@example.com", passwordEncoder.encode("pass123"), "ADMIN");
        admin.setEmailVerified(true);
        admin.setActive(true);
        userRepository.save(admin);
    }

    @Test
    void login_CustomerInStore_ShouldSucceed() throws Exception {
        LoginRequest request = new LoginRequest("client@example.com", "pass123");

        mockMvc.perform(post("/api/auth/login")
                .header("X-App-ID", "store")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void login_CustomerInDashboard_ShouldFail() throws Exception {
        LoginRequest request = new LoginRequest("client@example.com", "pass123");

        mockMvc.perform(post("/api/auth/login")
                .header("X-App-ID", "dashboard")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void login_AdminInStore_ShouldFail() throws Exception {
        LoginRequest request = new LoginRequest("admin@example.com", "pass123");

        mockMvc.perform(post("/api/auth/login")
                .header("X-App-ID", "store")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void login_AdminInDashboard_ShouldSucceed() throws Exception {
        LoginRequest request = new LoginRequest("admin@example.com", "pass123");

        mockMvc.perform(post("/api/auth/login")
                .header("X-App-ID", "dashboard")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    @org.springframework.security.test.context.support.WithMockUser(roles = "ADMIN")
    @Transactional
    void createEmployee_UsingExistingCustomerEmail_ShouldFail() throws Exception {
        com.atelie.ecommerce.api.admin.dto.CreateUserDTO request = new com.atelie.ecommerce.api.admin.dto.CreateUserDTO();
        request.setName("New Team Member");
        request.setEmail("client@example.com"); // Email already used by a CUSTOMER
        request.setPassword("newpass123");
        request.setRole("EMPLOYEE");

        mockMvc.perform(post("/api/admin/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict()); // Deve retornar 409 Conflict conforme regra de ecossistema separado
    }

    @Test
    @org.springframework.security.test.context.support.WithMockUser(roles = "EMPLOYEE")
    @Transactional
    void createEmployee_AsEmployee_ShouldFail() throws Exception {
        // Funcionário comum NÃO pode criar outro membro na equipe
        com.atelie.ecommerce.api.admin.dto.CreateUserDTO request = new com.atelie.ecommerce.api.admin.dto.CreateUserDTO();
        request.setName("Another Member");
        request.setEmail("new_member@example.com");
        request.setPassword("pass123");
        request.setRole("EMPLOYEE");

        mockMvc.perform(post("/api/admin/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @org.springframework.security.test.context.support.WithMockUser(roles = "ADMIN")
    @Transactional
    void createEmployee_AsAdmin_ShouldSucceed() throws Exception {
        com.atelie.ecommerce.api.admin.dto.CreateUserDTO request = new com.atelie.ecommerce.api.admin.dto.CreateUserDTO();
        request.setName("New Employee");
        request.setEmail("new_emp@example.com");
        request.setPassword("pass123");
        request.setRole("EMPLOYEE");

        mockMvc.perform(post("/api/admin/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }
}
