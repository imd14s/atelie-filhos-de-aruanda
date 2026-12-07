package com.atelie.ecommerce.api.marketing;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Integração — o texto de prévia (preheader) é salvo e lido nos modelos de automação e nas campanhas.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "ADMIN")
@DisplayName("Integração: texto de prévia dos e-mails")
class EmailPreheaderIntegrationTest {

    private static final String TEMPLATES = "/api/marketing/email-templates";
    private static final String CAMPAIGNS = "/api/marketing/campaigns";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Builds a template payload.
     *
     * @param preheader inbox preview text (null = omitted)
     * @return JSON body
     */
    private String templatePayload(final String preheader) throws Exception {
        var body = objectMapper.createObjectNode()
                .put("name", "Verificação de conta")
                .put("subject", "Seu código")
                .put("content", "<p>Olá {{name}}</p>")
                .put("automationType", "PASSWORD_CHANGE")
                .put("active", true);
        if (preheader != null) {
            body.put("preheader", preheader);
        }
        return objectMapper.writeValueAsString(body);
    }

    @Test
    @DisplayName("PHI01: modelo salva, devolve e permite apagar o texto de prévia")
    void template_savesReadsAndClearsPreheader() throws Exception {
        String created = mockMvc.perform(post(TEMPLATES).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(templatePayload("{{name}}, seu código chegou")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.preheader").value("{{name}}, seu código chegou"))
                .andReturn().getResponse().getContentAsString();
        String templateId = objectMapper.readTree(created).get("id").asText();

        mockMvc.perform(get(TEMPLATES + "/" + templateId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preheader").value("{{name}}, seu código chegou"));

        mockMvc.perform(put(TEMPLATES + "/" + templateId).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(templatePayload(null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preheader").doesNotExist());
    }

    @Test
    @DisplayName("PHI02: modelo recusa texto de prévia com mais de 150 caracteres")
    void template_rejectsLongPreheader() throws Exception {
        mockMvc.perform(post(TEMPLATES).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(templatePayload("a".repeat(151))))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @DisplayName("PHI03: campanha salva, devolve e edita o texto de prévia")
    void campaign_savesAndUpdatesPreheader() throws Exception {
        var body = objectMapper.createObjectNode()
                .put("name", "Coleção de verão")
                .put("subject", "Chegou a coleção nova")
                .put("content", "<p>Veja as novidades</p>")
                .put("audience", "NEWSLETTER_SUBSCRIBERS")
                .put("preheader", "Peças feitas à mão, frete grátis hoje");
        String created = mockMvc.perform(post(CAMPAIGNS).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.preheader").value("Peças feitas à mão, frete grátis hoje"))
                .andReturn().getResponse().getContentAsString();
        JsonNode campaign = objectMapper.readTree(created);

        body.put("preheader", "Últimas unidades");
        mockMvc.perform(put(CAMPAIGNS + "/" + campaign.get("id").asText()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preheader").value("Últimas unidades"));
    }

    @Test
    @DisplayName("PHI04: campanha recusa texto de prévia com mais de 150 caracteres")
    void campaign_rejectsLongPreheader() throws Exception {
        var body = objectMapper.createObjectNode()
                .put("name", "Campanha")
                .put("subject", "Assunto")
                .put("content", "<p>x</p>")
                .put("preheader", "b".repeat(151));
        mockMvc.perform(post(CAMPAIGNS).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().is4xxClientError());
    }
}
