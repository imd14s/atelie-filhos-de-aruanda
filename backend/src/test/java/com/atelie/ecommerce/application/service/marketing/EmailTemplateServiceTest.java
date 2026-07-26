package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.auth.gateway.UserGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.marketing.gateway.EmailTemplateGateway;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;

@ExtendWith(MockitoExtension.class)
class EmailTemplateServiceTest {

    @Mock
    private EmailTemplateGateway templateGateway;

    @Mock
    private com.atelie.ecommerce.domain.media.MediaCleanupRegistrar mediaCleanupRegistrar;

    @Mock
    private DynamicConfigService configService;

    @Mock
    private EmailSignatureService signatureService;

    @Mock
    private ProductGateway productGateway;

    @Mock
    private UserGateway userGateway;

    private EmailTemplateService templateService;

    private static final UUID TEMPLATE_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        templateService = new EmailTemplateService(
                templateGateway, mediaCleanupRegistrar, configService,
                signatureService, productGateway, userGateway);
    }

    @Test
    @DisplayName("[CF] listAll - Sucesso")
    void listAll_Success() {
        when(templateGateway.findAll()).thenReturn(List.of(new EmailTemplate()));
        List<EmailTemplate> result = templateService.getAllTemplates();
        assertFalse(result.isEmpty());
    }

    @Test
    @DisplayName("[CF] getById - Sucesso")
    void getById_Success() {
        EmailTemplate domain = new EmailTemplate();
        when(templateGateway.findById(TEMPLATE_ID)).thenReturn(Optional.of(domain));
        EmailTemplate result = templateService.getTemplateById(TEMPLATE_ID);
        assertNotNull(result);
    }

    @Test
    @DisplayName("[FE] getById - Não encontrado")
    void getById_NotFound() {
        when(templateGateway.findById(TEMPLATE_ID)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> templateService.getTemplateById(TEMPLATE_ID));
    }

    @Test
    @DisplayName("[CF] save - Sucesso")
    void save_Success() {
        EmailTemplate domain = new EmailTemplate();
        when(templateGateway.save(any())).thenAnswer(i -> i.getArgument(0));
        EmailTemplate result = templateService.saveTemplate(domain);
        assertNotNull(result);
        verify(templateGateway).save(any());
    }

    @Test
    @DisplayName("[CF] updateTemplate - Deve fazer merge dos campos nao nulos")
    void updateTemplate_ShouldMergeNonNullFields() {
        EmailTemplate existing = EmailTemplate.builder()
                .id(TEMPLATE_ID)
                .name("Original Name")
                .subject("Original Subject")
                .content("Original Content")
                .signatureId(UUID.randomUUID())
                .automationType(AutomationType.CAMPAIGN)
                .automationDescription("Original Desc")
                .active(true)
                .build();

        EmailTemplate partialUpdate = EmailTemplate.builder()
                .id(TEMPLATE_ID)
                .name("Updated Name")
                .subject(null)
                .content(null)
                .signatureId(null)
                .automationType(null)
                .automationDescription("New Desc")
                .active(false)
                .build();

        when(templateGateway.findById(TEMPLATE_ID)).thenReturn(Optional.of(existing));
        when(templateGateway.save(any())).thenAnswer(i -> i.getArgument(0));

        EmailTemplate result = templateService.updateTemplate(TEMPLATE_ID, partialUpdate);

        assertEquals("Updated Name", result.getName());
        assertEquals("Original Subject", result.getSubject());
        assertEquals("Original Content", result.getContent());
        assertEquals(AutomationType.CAMPAIGN, result.getAutomationType());
        assertNull(result.getSignatureId());
        assertEquals("New Desc", result.getAutomationDescription());
        assertFalse(result.isActive());
    }

    @Test
    @DisplayName("[CF] updateTemplate - Deve preservar automationType original quando null no update")
    void updateTemplate_ShouldPreserveAutomationTypeWhenNullInUpdate() {
        EmailTemplate existing = EmailTemplate.builder()
                .id(TEMPLATE_ID)
                .name("Name")
                .subject("Subject")
                .content("Content")
                .automationType(AutomationType.USER_VERIFY)
                .active(true)
                .build();

        EmailTemplate partialUpdate = EmailTemplate.builder()
                .id(TEMPLATE_ID)
                .name("New Name")
                .subject(null)
                .content(null)
                .automationType(null)
                .active(true)
                .build();

        when(templateGateway.findById(TEMPLATE_ID)).thenReturn(Optional.of(existing));
        when(templateGateway.save(any())).thenAnswer(i -> i.getArgument(0));

        EmailTemplate result = templateService.updateTemplate(TEMPLATE_ID, partialUpdate);

        assertEquals(AutomationType.USER_VERIFY, result.getAutomationType());
    }

    @Test
    @DisplayName("[FE] updateTemplate - Deve lancar excecao quando template nao encontrado")
    void updateTemplate_ShouldThrowWhenNotFound() {
        when(templateGateway.findById(TEMPLATE_ID)).thenReturn(Optional.empty());

        EmailTemplate partialUpdate = EmailTemplate.builder().id(TEMPLATE_ID).name("Name").build();

        assertThrows(NoSuchElementException.class, () -> templateService.updateTemplate(TEMPLATE_ID, partialUpdate));
        verify(templateGateway, never()).save(any());
    }

    @Test
    @DisplayName("[CF] delete - Sucesso")
    void delete_Success() {
        templateService.deleteTemplate(TEMPLATE_ID);
        verify(templateGateway).deleteById(TEMPLATE_ID);
    }
}
