package com.atelie.ecommerce.api.crm;

import com.atelie.ecommerce.application.service.crm.CustomerMessageService;
import com.atelie.ecommerce.domain.crm.model.CustomerMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ContactControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CustomerMessageService messageService;

    @Test
    void submitContactForm_ValidRequest_ReturnsNoContent() throws Exception {
        CustomerMessage message = CustomerMessage.builder()
                .id("msg-" + UUID.randomUUID())
                .name("John Doe")
                .email("john@example.com")
                .subject("Support")
                .message("Need help")
                .build();

        doNothing().when(messageService).receiveContactForm(any(CustomerMessage.class));

        String requestBody = """
            {
                "name": "John Doe",
                "email": "john@example.com",
                "subject": "Support",
                "message": "Need help"
            }
            """;

        mockMvc.perform(post("/api/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isNoContent());

        verify(messageService, times(1)).receiveContactForm(any(CustomerMessage.class));
    }

    @Test
    void submitContactForm_MissingName_ReturnsBadRequest() throws Exception {
        String requestBody = """
            {
                "email": "john@example.com",
                "subject": "Support",
                "message": "Need help"
            }
            """;

        mockMvc.perform(post("/api/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());

        verify(messageService, never()).receiveContactForm(any());
    }

    @Test
    void submitContactForm_MissingEmail_ReturnsBadRequest() throws Exception {
        String requestBody = """
            {
                "name": "John Doe",
                "subject": "Support",
                "message": "Need help"
            }
            """;

        mockMvc.perform(post("/api/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());

        verify(messageService, never()).receiveContactForm(any());
    }

    @Test
    void submitContactForm_InvalidEmailFormat_ReturnsBadRequest() throws Exception {
        String requestBody = """
            {
                "name": "John Doe",
                "email": "invalid-email",
                "subject": "Support",
                "message": "Need help"
            }
            """;

        mockMvc.perform(post("/api/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());

        verify(messageService, never()).receiveContactForm(any());
    }

    @Test
    void submitContactForm_EmptyMessage_ReturnsBadRequest() throws Exception {
        String requestBody = """
            {
                "name": "John Doe",
                "email": "john@example.com",
                "subject": "Support",
                "message": ""
            }
            """;

        mockMvc.perform(post("/api/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());

        verify(messageService, never()).receiveContactForm(any());
    }
}