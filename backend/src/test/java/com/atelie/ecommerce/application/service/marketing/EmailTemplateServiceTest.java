package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailTemplateEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailTemplateRepository;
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
    private JpaEmailTemplateRepository templateRepository;

    @InjectMocks
    private EmailTemplateService templateService;

    private static final UUID TEMPLATE_ID = UUID.randomUUID();
    private static final String SLUG = "test-slug";

    @Test
    @DisplayName("listAll - Sucesso")
    void listAll_Success() {
        when(templateRepository.findAll()).thenReturn(List.of(new EmailTemplateEntity()));
        List<EmailTemplate> result = templateService.getAllTemplates();
        assertFalse(result.isEmpty());
    }

    @Test
    @DisplayName("getById - Sucesso e Erro")
    void getById_Ddt() {
        // Found
        EmailTemplateEntity entity = new EmailTemplateEntity();
        when(templateRepository.findById(TEMPLATE_ID)).thenReturn(Optional.of(entity));
        EmailTemplate result = templateService.getTemplateById(TEMPLATE_ID);
        assertNotNull(result);

        // Not Found
        when(templateRepository.findById(TEMPLATE_ID)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> templateService.getTemplateById(TEMPLATE_ID));
    }

    @Test
    @DisplayName("getBySlug - Sucesso e Erro")
    void getBySlug_Ddt() {
        // Found
        EmailTemplateEntity entity = new EmailTemplateEntity();
        when(templateRepository.findBySlug(SLUG)).thenReturn(Optional.of(entity));
        EmailTemplate result = templateService.getBySlug(SLUG);
        assertNotNull(result);

        // Not Found
        when(templateRepository.findBySlug(SLUG)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> templateService.getBySlug(SLUG));
    }

    @Test
    @DisplayName("save - Sucesso")
    void save_Success() {
        EmailTemplate domain = new EmailTemplate();
        domain.setSlug(SLUG);
        
        when(templateRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        EmailTemplate result = templateService.saveTemplate(domain);
        
        assertNotNull(result);
        verify(templateRepository).save(any());
    }

    @Test
    @DisplayName("delete - Sucesso e Erro")
    void delete_Ddt() {
        // Found
        templateService.deleteTemplate(TEMPLATE_ID);
        verify(templateRepository).deleteById(TEMPLATE_ID);
    }

    @Test
    @DisplayName("Mapping - toEntity casos")
    void toEntity_Mapping() {
        assertNull(templateService.toEntity(null));

        EmailTemplate domain = new EmailTemplate();
        domain.setId(TEMPLATE_ID);
        domain.setSlug(SLUG);
        
        EmailTemplateEntity entity = templateService.toEntity(domain);
        assertNotNull(entity);
        assertEquals(TEMPLATE_ID, entity.getId());
        assertEquals(SLUG, entity.getSlug());
    }
}
