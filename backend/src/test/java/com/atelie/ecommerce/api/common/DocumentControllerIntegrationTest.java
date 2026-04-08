package com.atelie.ecommerce.api.common;

import com.atelie.ecommerce.application.dto.common.DocumentValidateRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DocumentControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Deve validar CPF com sucesso")
    void testValidateValidCPF() throws Exception {
        DocumentValidateRequest request = new DocumentValidateRequest("67563895809", "CPF");

        mockMvc.perform(post("/api/documents/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true));
    }

    @Test
    @DisplayName("Deve retornar erro para CPF inválido")
    void testValidateInvalidCPF() throws Exception {
        DocumentValidateRequest request = new DocumentValidateRequest("12345678900", "CPF");
        
        mockMvc.perform(post("/api/documents/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("Deve validar CNPJ com sucesso")
    void testValidateValidCNPJ() throws Exception {
        DocumentValidateRequest request = new DocumentValidateRequest("99802806000160", "CNPJ");

        mockMvc.perform(post("/api/documents/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true));
    }

    @Test
    @DisplayName("Deve retornar erro para CNPJ inválido")
    void testValidateInvalidCNPJ() throws Exception {
        DocumentValidateRequest request = new DocumentValidateRequest("12345678000199", "CNPJ");
        
        mockMvc.perform(post("/api/documents/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("Deve retornar erro para documento ausente")
    void testValidateMissingDocument() throws Exception {
        DocumentValidateRequest request = new DocumentValidateRequest(null, "CPF");
        
        mockMvc.perform(post("/api/documents/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("Deve retornar erro para tipo de documento ausente")
    void testValidateMissingType() throws Exception {
        DocumentValidateRequest request = new DocumentValidateRequest("67563895809", null);
        
        mockMvc.perform(post("/api/documents/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }
}