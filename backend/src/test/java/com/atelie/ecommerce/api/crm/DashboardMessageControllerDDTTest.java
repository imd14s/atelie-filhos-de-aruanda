package com.atelie.ecommerce.api.crm;

import com.atelie.ecommerce.application.dto.crm.MessageReplyRequest;
import com.atelie.ecommerce.application.dto.crm.MessageResponse;
import com.atelie.ecommerce.application.service.crm.CustomerMessageService;
import com.atelie.ecommerce.domain.crm.model.CustomerMessage;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DashboardMessageControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CustomerMessageService messageService;

    private UserPrincipal adminPrincipal;

    @BeforeEach
    void setUp() {
        adminPrincipal = UserPrincipal.create(
                UUID.randomUUID().toString(),
                "Admin",
                "admin@test.com",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")),
                false
        );
    }

    private void mockAdminAuthentication() {
        Authentication auth = new UsernamePasswordAuthenticationToken(adminPrincipal, null, adminPrincipal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    void getAllMessages_NoFilter_ReturnsAllMessages() throws Exception {
        mockAdminAuthentication();
        List<CustomerMessage> messages = List.of(createTestMessage("msg-1", false), createTestMessage("msg-2", true));
        when(messageService.getAllMessages()).thenReturn(messages);

        mockMvc.perform(get("/api/admin/messages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        verify(messageService, times(1)).getAllMessages();
    }

    @Test
    void getAllMessages_RepliedTrue_ReturnsOnlyReplied() throws Exception {
        mockAdminAuthentication();
        List<CustomerMessage> messages = List.of(createTestMessage("msg-1", true));
        when(messageService.getAllMessages()).thenReturn(messages);

        mockMvc.perform(get("/api/admin/messages").param("replied", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(messageService, times(1)).getAllMessages();
    }

    @Test
    void getAllMessages_RepliedFalse_ReturnsOnlyPending() throws Exception {
        mockAdminAuthentication();
        List<CustomerMessage> messages = List.of(createTestMessage("msg-1", false));
        when(messageService.getPendingMessages()).thenReturn(messages);

        mockMvc.perform(get("/api/admin/messages").param("replied", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(messageService, times(1)).getPendingMessages();
    }

    @Test
    void replyToMessage_ValidRequest_ReturnsMessageResponse() throws Exception {
        mockAdminAuthentication();
        CustomerMessage savedMessage = CustomerMessage.builder()
                .id("msg-1")
                .name("Test User")
                .email("test@example.com")
                .subject("Test Subject")
                .message("Test Message")
                .reply("Thank you for contacting us!")
                .replied(true)
                .createdAt(LocalDateTime.now())
                .repliedAt(LocalDateTime.now())
                .build();

        when(messageService.replyToMessage(anyString(), anyString())).thenReturn(savedMessage);

        String requestBody = """
            {
                "reply": "Thank you for contacting us!"
            }
            """;

        mockMvc.perform(post("/api/admin/messages/msg-id-123/reply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("Thank you for contacting us!"))
                .andExpect(jsonPath("$.replied").value(true));

        verify(messageService, times(1)).replyToMessage(anyString(), anyString());
    }

    @Test
    void replyToMessage_EmptyReply_ReturnsBadRequest() throws Exception {
        mockAdminAuthentication();
        String requestBody = """
            {
                "reply": ""
            }
            """;

        mockMvc.perform(post("/api/admin/messages/msg-id-123/reply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isUnprocessableEntity());

        verify(messageService, never()).replyToMessage(anyString(), anyString());
    }

    private CustomerMessage createTestMessage(String id, boolean replied) {
        return CustomerMessage.builder()
                .id(id)
                .name("Test User")
                .email("test@example.com")
                .subject("Test Subject")
                .message("Test Message")
                .reply(replied ? "Test Reply" : null)
                .replied(replied)
                .createdAt(LocalDateTime.now())
                .repliedAt(replied ? LocalDateTime.now() : null)
                .build();
    }
}