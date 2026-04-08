package com.atelie.ecommerce.api.common;

import com.atelie.ecommerce.application.dto.common.DocumentValidateRequest;
import org.junit.jupiter.api.Test;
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
    void testValidateValidCPF() throws Exception {
        DocumentValidateRequest request = new DocumentValidateRequest();
        request.setDocument("123.456.789-09");
        request.setDocumentType("CPF");
        
        mockMvc.perform(post("/api/documents/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void testValidateInvalidCPF() throws Exception {
        DocumentValidateRequest request = new DocumentValidateRequest();
        request.setDocument("123.456.789-00");
        request.setDocumentType("CPF");
        
        mockMvc.perform(post("/api/documents/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void testValidateValidCNPJ() throws Exception {
        DocumentValidateRequest request = new DocumentValidateRequest();
        request.setDocument("12.345.678/0001-90");
        request.setDocumentType("CNPJ");
        
        mockMvc.perform(post("/api/documents/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void testValidateInvalidCNPJ() throws Exception {
        DocumentValidateRequest request = new DocumentValidateRequest();
        request.setDocument("12.345.678/0001-00");
        request.setDocumentType("CNPJ");
        
        mockMvc.perform(post("/api/documents/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void testValidateInvalidDocumentType() throws Exception {
        DocumentValidateRequest request = new DocumentValidateRequest();
        request.setDocument("12345678909");
        request.setDocumentType("INVALIDO");
        
        mockMvc.perform(post("/api/documents/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Tipo de documento inválido. Use CPF ou CNPJ."));
    }

    @Test
    void testValidateMissingDocument() throws Exception {
        DocumentValidateRequest request = new DocumentValidateRequest();
        request.setDocument("");
        request.setDocumentType("CPF");
        
        mockMvc.perform(post("/api/documents/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }
}