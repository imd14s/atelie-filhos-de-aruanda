package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.application.service.marketing.EmailCampaignService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class EmailCampaignControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmailCampaignService campaignService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldStartCampaign_WhenStatusIsStart() throws Exception {
        UUID id = UUID.randomUUID();
        doNothing().when(campaignService).startCampaign(id);

        mockMvc.perform(patch("/api/marketing/campaigns/" + id + "/status")
                .content("{\"action\":\"START\"}")
                .contentType(MediaType.APPLICATION_JSON)
                .with(csrf()))
                .andExpect(status().isOk());

        verify(campaignService).startCampaign(id);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldCancelCampaign_WhenStatusIsCancel() throws Exception {
        UUID id = UUID.randomUUID();
        doNothing().when(campaignService).cancelCampaign(id);

        mockMvc.perform(patch("/api/marketing/campaigns/" + id + "/status")
                .content("{\"action\":\"CANCEL\"}")
                .contentType(MediaType.APPLICATION_JSON)
                .with(csrf()))
                .andExpect(status().isOk());

        verify(campaignService).cancelCampaign(id);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldReturnBadRequest_WhenStatusIsInvalid() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(patch("/api/marketing/campaigns/" + id + "/status")
                .content("{\"action\":\"INVALID\"}")
                .contentType(MediaType.APPLICATION_JSON)
                .with(csrf()))
                .andExpect(status().isUnprocessableEntity());
    }
}
