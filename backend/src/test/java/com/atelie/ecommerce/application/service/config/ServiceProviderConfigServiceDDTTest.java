package com.atelie.ecommerce.application.service.config;

import com.atelie.ecommerce.domain.service.model.ServiceProviderConfig;
import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("[DDT] ServiceProviderConfigService - Data-Driven Tests")
class ServiceProviderConfigServiceDDTTest {

    @Mock
    private ServiceProviderConfigGateway gateway;

    @InjectMocks
    private ServiceProviderConfigService serviceProviderConfigService;

    @BeforeEach
    void setUp() {
    }

    @Test
    @DisplayName("[CF] List all configs should return all provider configs")
    void listAll_ShouldReturnAll() {
        ServiceProviderConfig config1 = ServiceProviderConfig.builder()
            .id(UUID.randomUUID())
            .providerId(UUID.randomUUID())
            .environment("PROD")
            .providerCode("MERCADOPAGO")
            .build();
            
        ServiceProviderConfig config2 = ServiceProviderConfig.builder()
            .id(UUID.randomUUID())
            .providerId(UUID.randomUUID())
            .environment("DEV")
            .providerCode("STRIPE")
            .build();

        when(gateway.findAll()).thenReturn(List.of(config1, config2));

        List<ServiceProviderConfig> result = serviceProviderConfigService.listAll();

        assertEquals(2, result.size());
        verify(gateway).findAll();
    }

    @Test
    @DisplayName("[CF] Get config by provider and environment should return config")
    void getConfig_ExistingProviderAndEnv_ShouldReturnConfig() {
        UUID providerId = UUID.randomUUID();
        ServiceProviderConfig config = ServiceProviderConfig.builder()
            .id(UUID.randomUUID())
            .providerId(providerId)
            .environment("PROD")
            .providerCode("MERCADOPAGO")
            .version(1)
            .build();

        when(gateway.findTopByProviderIdAndEnvironmentOrderByVersionDesc(providerId, "PROD"))
            .thenReturn(Optional.of(config));

        Optional<ServiceProviderConfig> result = serviceProviderConfigService.getConfig(providerId, "PROD");

        assertTrue(result.isPresent());
        assertEquals("PROD", result.get().getEnvironment());
    }

    @Test
    @DisplayName("[CF] Get config by non-existing provider should return empty")
    void getConfig_NonExistingProvider_ShouldReturnEmpty() {
        UUID providerId = UUID.randomUUID();
        
        when(gateway.findTopByProviderIdAndEnvironmentOrderByVersionDesc(providerId, "PROD"))
            .thenReturn(Optional.empty());

        Optional<ServiceProviderConfig> result = serviceProviderConfigService.getConfig(providerId, "PROD");

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("[CF] Upsert new config should create new config with version 1")
    void upsert_NewConfig_ShouldCreateWithVersion1() {
        UUID providerId = UUID.randomUUID();
        
        when(gateway.findTopByProviderIdAndEnvironmentOrderByVersionDesc(providerId, "PROD"))
            .thenReturn(Optional.empty());
        when(gateway.save(any(ServiceProviderConfig.class))).thenAnswer(invocation -> {
            ServiceProviderConfig config = invocation.getArgument(0);
            config.setId(UUID.randomUUID());
            return config;
        });
        doNothing().when(gateway).refresh();

        ServiceProviderConfig result = serviceProviderConfigService.upsert(
            providerId, "PROD", "MERCADOPAGO", "{\"apiKey\": \"test\"}"
        );

        assertNotNull(result);
        assertEquals(1, result.getVersion());
        assertTrue(result.isActive());
        verify(gateway).save(any(ServiceProviderConfig.class));
    }

    @Test
    @DisplayName("[CF] Upsert existing config should increment version")
    void upsert_ExistingConfig_ShouldIncrementVersion() {
        UUID providerId = UUID.randomUUID();
        
        ServiceProviderConfig existingConfig = ServiceProviderConfig.builder()
            .id(UUID.randomUUID())
            .providerId(providerId)
            .environment("PROD")
            .version(2)
            .build();

        when(gateway.findTopByProviderIdAndEnvironmentOrderByVersionDesc(providerId, "PROD"))
            .thenReturn(Optional.of(existingConfig));
        when(gateway.save(any(ServiceProviderConfig.class))).thenAnswer(invocation -> {
            ServiceProviderConfig config = invocation.getArgument(0);
            return config;
        });
        doNothing().when(gateway).refresh();

        ServiceProviderConfig result = serviceProviderConfigService.upsert(
            providerId, "PROD", "MERCADOPAGO", "{\"apiKey\": \"new-test\"}"
        );

        assertEquals(3, result.getVersion());
    }

    @Test
    @DisplayName("[BC] Empty list should return empty")
    void listAll_EmptyList_ShouldReturnEmpty() {
        when(gateway.findAll()).thenReturn(List.of());

        List<ServiceProviderConfig> result = serviceProviderConfigService.listAll();

        assertTrue(result.isEmpty());
    }
}