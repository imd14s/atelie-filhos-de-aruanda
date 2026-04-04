package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.application.service.marketing.EmailQueueService;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class EmailQueueControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmailQueueService emailQueueService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldRetrySingleEmail() throws Exception {
        UUID id = UUID.randomUUID();
        EmailQueue mockResult = mock(EmailQueue.class);
        when(emailQueueService.retry(id)).thenReturn(mockResult);

        mockMvc.perform(post("/api/marketing/email-queue/" + id + "/retries")
                .with(csrf()))
                .andExpect(status().isOk());

        verify(emailQueueService).retry(id);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldRetryAllFailed() throws Exception {
        doNothing().when(emailQueueService).retryAllFailed();

        mockMvc.perform(post("/api/marketing/email-queue/retries")
                .with(csrf()))
                .andExpect(status().isOk());

        verify(emailQueueService).retryAllFailed();
    }
}
