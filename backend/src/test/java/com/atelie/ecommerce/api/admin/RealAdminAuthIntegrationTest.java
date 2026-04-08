package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.dto.auth.LoginRequest;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@org.springframework.test.annotation.DirtiesContext
@Transactional
public class RealAdminAuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JpaUserRepository userRepository;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    private static final String ADMIN_EMAIL = "admin@test.com";
    private static final String ADMIN_PASSWORD = "admin-password-test";

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        // Garantir que o usuário exista independente do Bootstrap do Spring
        if (userRepository.findByEmail(ADMIN_EMAIL).isEmpty()) {
            com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity admin = 
                new com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity(
                    "Admin Test", ADMIN_EMAIL, passwordEncoder.encode(ADMIN_PASSWORD), "ADMIN"
                );
            userRepository.save(admin);
        }
    }

    @Test
    void fullAdminFlow_ShouldWork() throws Exception {
        // 1. Login via Controller
        LoginRequest loginRequest = new LoginRequest(ADMIN_EMAIL, ADMIN_PASSWORD);
        
        mockMvc.perform(post("/api/auth/login")
                .header("X-App-ID", "dashboard")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
                .andDo(print())
                .andExpect(status().isOk());

        // 2. Pegar o token do cookie e testar rota protegida
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .header("X-App-ID", "dashboard")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
                .andReturn();

        jakarta.servlet.http.Cookie cookie = loginResult.getResponse().getCookie("auth_token_admin");
        String token = cookie != null ? cookie.getValue() : "";

        mockMvc.perform(get("/api/admin/configs")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }
}

