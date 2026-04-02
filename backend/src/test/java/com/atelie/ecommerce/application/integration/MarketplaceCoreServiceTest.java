package com.atelie.ecommerce.application.integration;

import com.atelie.ecommerce.domain.integration.model.MarketplaceIntegration;
import com.atelie.ecommerce.infrastructure.persistence.integration.entity.MarketplaceIntegrationEntity;
import com.atelie.ecommerce.infrastructure.persistence.integration.repository.JpaMarketplaceIntegrationRepository;
import com.atelie.ecommerce.infrastructure.security.EncryptionUtility;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MarketplaceCoreServiceTest {

    @Mock
    private MarketplaceIntegrationFactory factory;

    @Mock
    private JpaMarketplaceIntegrationRepository repository;

    @Mock
    private EncryptionUtility encryptionUtility;

    @Mock
    private com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository productRepository;

    @Mock
    private com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository categoryRepository;

    @Mock
    private com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository providerRepository;

    private MarketplaceCoreService coreService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        coreService = new MarketplaceCoreService(factory, repository, encryptionUtility, objectMapper,
                productRepository, categoryRepository, providerRepository);
    }

    @Test
    void testCreateIntegration_NewIntegration_ShouldCreateIntegrationRecord() {
        // Arrange
        String provider = "mercadolivre";
        String accountName = "ML Principal";

        when(repository.save(any(MarketplaceIntegrationEntity.class)))
                .thenAnswer(invocation -> {
                    MarketplaceIntegrationEntity e = invocation.getArgument(0);
                    e.setId(UUID.randomUUID());
                    return e;
                });

        // Act
        MarketplaceIntegration result = coreService.createIntegration(provider, accountName);

        // Assert
        assertNotNull(result);
        assertEquals(provider, result.getProvider());
        assertEquals(accountName, result.getAccountName());
        assertFalse(result.isActive(), "New integration should not be active until OAuth is completed");

        verify(repository).save(any(MarketplaceIntegrationEntity.class));
    }

    @Test
    void testGetAllIntegrations_Success() {
        // Arrange
        MarketplaceIntegrationEntity entity = new MarketplaceIntegrationEntity("shopee", true);
        entity.setId(UUID.randomUUID());
        when(repository.findAll()).thenReturn(List.of(entity));

        // Act
        List<MarketplaceIntegration> result = coreService.getAllIntegrations();

        // Assert
        assertEquals(1, result.size());
        assertEquals("shopee", result.get(0).getProvider());
        verify(repository).findAll();
    }
}
