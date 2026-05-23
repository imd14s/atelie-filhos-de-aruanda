package com.atelie.ecommerce.infrastructure.persistence.marketing;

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

import com.atelie.ecommerce.domain.marketing.model.EmailSignature;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailSignatureEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.mapper.EmailSignaturePersistenceMapper;

@ExtendWith(MockitoExtension.class)
class EmailSignaturePersistenceGatewayTest {

    @Mock
    private JpaEmailSignatureRepository repository;

    @Mock
    private EmailSignaturePersistenceMapper mapper;

    private EmailSignaturePersistenceGateway gateway;

    private static final UUID SIGNATURE_ID = UUID.randomUUID();
    private static final LocalDateTime ORIGINAL_CREATED_AT = LocalDateTime.of(2026, 1, 15, 10, 0);

    @BeforeEach
    void setUp() {
        gateway = new EmailSignaturePersistenceGateway(repository, mapper);
    }

    @Test
    @DisplayName("[CF] save - Update deve preservar createdAt da entity existente")
    void save_UpdateShouldPreserveCreatedAt() {
        EmailSignature domain = EmailSignature.builder()
                .id(SIGNATURE_ID)
                .name("Assinatura Atualizada")
                .ownerName("Everson")
                .role("Direcao")
                .email("everson@test.com")
                .whatsapp("(11) 95348-2232")
                .logoUrl("http://localhost:8000/api/local-media/new-logo.png")
                .storeName("Atelie Filhos de Aruanda")
                .storeUrl("https://www.atelie.com.br")
                .motto("Novo motto")
                .createdAt(null)
                .build();

        EmailSignatureEntity entityFromMapper = new EmailSignatureEntity();
        entityFromMapper.setSignatureId(SIGNATURE_ID);
        entityFromMapper.setName("Assinatura Atualizada");
        entityFromMapper.setCreatedAt(null);

        EmailSignatureEntity existingEntity = new EmailSignatureEntity();
        existingEntity.setSignatureId(SIGNATURE_ID);
        existingEntity.setCreatedAt(ORIGINAL_CREATED_AT);

        EmailSignatureEntity savedEntity = new EmailSignatureEntity();
        savedEntity.setSignatureId(SIGNATURE_ID);
        savedEntity.setName("Assinatura Atualizada");
        savedEntity.setCreatedAt(ORIGINAL_CREATED_AT);

        EmailSignature savedDomain = EmailSignature.builder()
                .id(SIGNATURE_ID)
                .name("Assinatura Atualizada")
                .ownerName("Everson")
                .role("Direcao")
                .email("everson@test.com")
                .whatsapp("(11) 95348-2232")
                .logoUrl("http://localhost:8000/api/local-media/new-logo.png")
                .storeName("Atelie Filhos de Aruanda")
                .storeUrl("https://www.atelie.com.br")
                .motto("Novo motto")
                .createdAt(ORIGINAL_CREATED_AT)
                .build();

        when(mapper.toEntity(domain)).thenReturn(entityFromMapper);
        when(repository.findById(SIGNATURE_ID)).thenReturn(Optional.of(existingEntity));
        when(repository.save(entityFromMapper)).thenReturn(savedEntity);
        when(mapper.toDomain(savedEntity)).thenReturn(savedDomain);

        EmailSignature result = gateway.save(domain);

        assertEquals(ORIGINAL_CREATED_AT, entityFromMapper.getCreatedAt(),
                "createdAt deve ser preservado da entity existente antes do save");
        verify(repository).findById(SIGNATURE_ID);
        verify(repository).save(entityFromMapper);
    }

    @Test
    @DisplayName("[CF] save - Create (sem ID) nao deve buscar entity existente")
    void save_CreateShouldNotLookupExistingEntity() {
        EmailSignature domain = EmailSignature.builder()
                .id(null)
                .name("Nova Assinatura")
                .ownerName("Everson")
                .role("Direcao")
                .email("everson@test.com")
                .build();

        EmailSignatureEntity entityFromMapper = new EmailSignatureEntity();
        entityFromMapper.setSignatureId(null);
        entityFromMapper.setName("Nova Assinatura");

        EmailSignatureEntity savedEntity = new EmailSignatureEntity();
        savedEntity.setSignatureId(UUID.randomUUID());
        savedEntity.setName("Nova Assinatura");
        savedEntity.setCreatedAt(LocalDateTime.now());

        EmailSignature savedDomain = EmailSignature.builder()
                .id(savedEntity.getSignatureId())
                .name("Nova Assinatura")
                .ownerName("Everson")
                .createdAt(savedEntity.getCreatedAt())
                .build();

        when(mapper.toEntity(domain)).thenReturn(entityFromMapper);
        when(repository.save(entityFromMapper)).thenReturn(savedEntity);
        when(mapper.toDomain(savedEntity)).thenReturn(savedDomain);

        EmailSignature result = gateway.save(domain);

        verify(repository, never()).findById(any());
        verify(repository).save(entityFromMapper);
        assertNotNull(result.getId());
    }

    @Test
    @DisplayName("[CF] deleteById - Deve delegar ao repository")
    void deleteById_Success() {
        gateway.deleteById(SIGNATURE_ID);
        verify(repository).deleteById(SIGNATURE_ID);
    }

    @Test
    @DisplayName("[CF] findById - Deve mapear entity para domain")
    void findById_Success() {
        EmailSignatureEntity entity = new EmailSignatureEntity();
        entity.setSignatureId(SIGNATURE_ID);
        entity.setCreatedAt(ORIGINAL_CREATED_AT);

        EmailSignature domain = EmailSignature.builder()
                .id(SIGNATURE_ID)
                .createdAt(ORIGINAL_CREATED_AT)
                .build();

        when(repository.findById(SIGNATURE_ID)).thenReturn(Optional.of(entity));
        when(mapper.toDomain(entity)).thenReturn(domain);

        Optional<EmailSignature> result = gateway.findById(SIGNATURE_ID);

        assertTrue(result.isPresent());
        assertEquals(SIGNATURE_ID, result.get().getId());
        assertEquals(ORIGINAL_CREATED_AT, result.get().getCreatedAt());
    }
}
