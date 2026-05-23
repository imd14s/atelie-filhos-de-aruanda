package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.domain.marketing.gateway.EmailSignatureGateway;
import com.atelie.ecommerce.domain.marketing.model.EmailSignature;
import com.atelie.ecommerce.domain.media.MediaCleanupRegistrar;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailCampaignRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailQueueRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailTemplateRepository;

@ExtendWith(MockitoExtension.class)
class EmailSignatureServiceTest {

    @Mock
    private EmailSignatureGateway signatureGateway;

    @Mock
    private MediaCleanupRegistrar mediaCleanupRegistrar;

    @Mock
    private JpaEmailTemplateRepository templateRepository;

    @Mock
    private JpaEmailCampaignRepository campaignRepository;

    @Mock
    private JpaEmailQueueRepository queueRepository;

    private EmailSignatureService signatureService;

    private static final UUID SIGNATURE_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        signatureService = new EmailSignatureService(signatureGateway, mediaCleanupRegistrar,
                templateRepository, campaignRepository, queueRepository);
    }

    @Test
    @DisplayName("[CF] saveSignature - Deve delegar ao gateway")
    void saveSignature_Success() {
        EmailSignature domain = buildSignature(null);
        when(signatureGateway.save(any())).thenAnswer(i -> i.getArgument(0));
        EmailSignature result = signatureService.saveSignature(domain);
        assertNotNull(result);
        verify(signatureGateway).save(any());
    }

    @Test
    @DisplayName("[CF] findById - Sucesso")
    void findById_Success() {
        EmailSignature domain = buildSignature(SIGNATURE_ID);
        when(signatureGateway.findById(SIGNATURE_ID)).thenReturn(Optional.of(domain));
        EmailSignature result = signatureService.findById(SIGNATURE_ID);
        assertNotNull(result);
        assertEquals(SIGNATURE_ID, result.getId());
    }

    @Test
    @DisplayName("[FE] findById - Nao encontrado")
    void findById_NotFound() {
        when(signatureGateway.findById(SIGNATURE_ID)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> signatureService.findById(SIGNATURE_ID));
    }

    @Test
    @DisplayName("[CF] delete - Deve desvincular FKs antes de deletar")
    void delete_ShouldClearForeignKeyReferences() {
        EmailSignature domain = buildSignature(SIGNATURE_ID);
        domain.setLogoUrl("http://localhost:8000/api/local-media/logo.png");
        when(signatureGateway.findById(SIGNATURE_ID)).thenReturn(Optional.of(domain));

        signatureService.delete(SIGNATURE_ID);

        verify(templateRepository).clearSignatureId(SIGNATURE_ID);
        verify(campaignRepository).clearSignatureId(SIGNATURE_ID);
        verify(queueRepository).clearSignatureId(SIGNATURE_ID);
        verify(signatureGateway).deleteById(SIGNATURE_ID);
        verify(mediaCleanupRegistrar).scheduleCleanup(any());
    }

    @Test
    @DisplayName("[CF] delete - Sem logoUrl nao deve agendar cleanup de midia")
    void delete_NoLogoNoMediaCleanup() {
        EmailSignature domain = buildSignature(SIGNATURE_ID);
        domain.setLogoUrl(null);
        when(signatureGateway.findById(SIGNATURE_ID)).thenReturn(Optional.of(domain));

        signatureService.delete(SIGNATURE_ID);

        verify(templateRepository).clearSignatureId(SIGNATURE_ID);
        verify(campaignRepository).clearSignatureId(SIGNATURE_ID);
        verify(queueRepository).clearSignatureId(SIGNATURE_ID);
        verify(signatureGateway).deleteById(SIGNATURE_ID);
        verify(mediaCleanupRegistrar).scheduleCleanup(java.util.Collections.emptySet());
    }

    @Test
    @DisplayName("[FE] delete - Assinatura nao encontrada")
    void delete_NotFound() {
        when(signatureGateway.findById(SIGNATURE_ID)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> signatureService.delete(SIGNATURE_ID));
        verify(signatureGateway, never()).deleteById(any());
        verify(templateRepository, never()).clearSignatureId(any());
    }

    private EmailSignature buildSignature(UUID id) {
        return EmailSignature.builder()
                .id(id)
                .name("Assinatura Principal")
                .ownerName("Everson")
                .role("Direcao")
                .email("everson@test.com")
                .whatsapp("(11) 95348-2232")
                .logoUrl("")
                .storeName("Atelie Filhos de Aruanda")
                .storeUrl("https://www.atelie.com.br")
                .motto("Arte e Espiritualidade")
                .createdAt(LocalDateTime.now())
                .build();
    }
}
