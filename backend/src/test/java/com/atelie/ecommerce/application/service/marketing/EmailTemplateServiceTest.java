package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.gateway.EmailTemplateGateway;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailTemplateServiceTest {

    @Mock
    private EmailTemplateGateway templateGateway;

    @InjectMocks
    private EmailTemplateService templateService;

    private static final UUID TEMPLATE_ID = UUID.randomUUID();

    @Test
    @DisplayName("listAll - Sucesso")
    void listAll_Success() {
        when(templateGateway.findAll()).thenReturn(List.of(new EmailTemplate()));
        List<EmailTemplate> result = templateService.getAllTemplates();
        assertFalse(result.isEmpty());
    }

    @Test
    @DisplayName("getById - Sucesso e Erro")
    void getById_Ddt() {
        // Found
        EmailTemplate domain = new EmailTemplate();
        when(templateGateway.findById(TEMPLATE_ID)).thenReturn(Optional.of(domain));
        EmailTemplate result = templateService.getTemplateById(TEMPLATE_ID);
        assertNotNull(result);

        // Not Found
        when(templateGateway.findById(TEMPLATE_ID)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> templateService.getTemplateById(TEMPLATE_ID));
    }

    @Test
    @DisplayName("save - Sucesso")
    void save_Success() {
        EmailTemplate domain = new EmailTemplate();
        
        when(templateGateway.save(any())).thenAnswer(i -> i.getArgument(0));
        EmailTemplate result = templateService.saveTemplate(domain);
        
        assertNotNull(result);
        verify(templateGateway).save(any());
    }

    @Test
    @DisplayName("delete - Sucesso")
    void delete_Ddt() {
        templateService.deleteTemplate(TEMPLATE_ID);
        verify(templateGateway).deleteById(TEMPLATE_ID);
    }
}
