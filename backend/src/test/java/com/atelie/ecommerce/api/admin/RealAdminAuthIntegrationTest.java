package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.auth.dto.LoginRequest;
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

    @org.springframework.beans.factory.annotation.Value("${ADMIN_EMAIL}")
    private String adminEmail;

    @org.springframework.beans.factory.annotation.Value("${ADMIN_PASSWORD}")
    private String adminPassword;

    @Test
    void fullAdminFlow_ShouldWork() throws Exception {
        // 1. Login via Controller using injected credentials
        LoginRequest loginRequest = new LoginRequest(adminEmail, adminPassword);
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .header("X-App-ID", "dashboard")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn();

        jakarta.servlet.http.Cookie cookie = loginResult.getResponse().getCookie("auth_token_admin");
        String token = cookie != null ? cookie.getValue() : "";

        // 2. Access Admin Route
        mockMvc.perform(get("/api/admin/configs")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }
}

