package com.atelie.ecommerce.api.auth;

import com.atelie.ecommerce.application.dto.auth.PasswordResetRequest;
import com.atelie.ecommerce.application.dto.auth.ResetPasswordCommitRequest;
import com.atelie.ecommerce.application.service.auth.PasswordResetService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PasswordResetControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PasswordResetService passwordResetService;

    @Test
    void requestReset_ValidEmail_ShouldReturnOk() throws Exception {
        PasswordResetRequest request = new PasswordResetRequest("test@example.com");
        doNothing().when(passwordResetService).requestReset(anyString());

        mockMvc.perform(post("/api/auth/password-reset/requests")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void requestReset_InvalidEmail_ShouldReturnBadRequest() throws Exception {
        PasswordResetRequest request = new PasswordResetRequest("invalid-email");

        mockMvc.perform(post("/api/auth/password-reset/requests")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void resetPassword_ValidToken_ShouldReturnOk() throws Exception {
        ResetPasswordCommitRequest request = new ResetPasswordCommitRequest("valid-token", "new-password123", "new-password123");
        doNothing().when(passwordResetService).resetPassword(anyString(), anyString());

        mockMvc.perform(post("/api/auth/password-reset/confirm")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent());
    }

    @Test
    void resetPassword_InvalidToken_ShouldReturnBadRequest() throws Exception {
        ResetPasswordCommitRequest request = new ResetPasswordCommitRequest("invalid-token", "new-password123", "new-password123");
        doThrow(new IllegalArgumentException("Token inválido ou expirado."))
                .when(passwordResetService).resetPassword(anyString(), anyString());

        mockMvc.perform(post("/api/auth/password-reset/confirm")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }
}
