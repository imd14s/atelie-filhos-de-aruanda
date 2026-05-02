package com.atelie.ecommerce.infrastructure.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderConfigRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderConfigEntity;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;

/**
 * DDT: JpaServiceProviderConfigGatewayDDTTest Matriz de dados para validação de gateway de configuração de provedor.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: JpaServiceProviderConfigGateway - Matriz de Gateway de Config")
class JpaServiceProviderConfigGatewayDDTTest {

	@Mock
	private JpaServiceProviderRepository providerRepo;

	@Mock
	private JpaServiceProviderConfigRepository configRepo;

	@Mock
	private DynamicConfigService dynamicConfigService;

	private final Clock clock = Clock.fixed(Instant.parse("2023-01-01T10:00:00Z"), ZoneId.of("UTC"));

	private JpaServiceProviderConfigGateway gateway;

	@BeforeEach
	void setUp() {
		gateway = new JpaServiceProviderConfigGateway(providerRepo, configRepo, dynamicConfigService, clock);
	}

	@Test
	@DisplayName("DDT: Find Config JSON - Success with Fallback and Cache")
	void findConfigJson_Success() {
		UUID providerId = UUID.randomUUID();
		String providerCode = "PROV1";
		String environment = "dev"; // Should fallback to PRODUCTION in this implementation

		ServiceProviderEntity provider = mock(ServiceProviderEntity.class);
		when(provider.getId()).thenReturn(providerId);
		when(providerRepo.findByCode(providerCode)).thenReturn(Optional.of(provider));

		ServiceProviderConfigEntity configEntity = mock(ServiceProviderConfigEntity.class);
		when(configEntity.getConfigJson()).thenReturn("{\"key\": \"val\"}");
		when(configRepo.findTopByProviderIdAndEnvironmentIgnoreCaseOrderByVersionDesc(providerId, "PRODUCTION"))
				.thenReturn(Optional.of(configEntity));

		// First call (Cache Miss)
		Optional<String> result1 = gateway.findConfigJson(providerCode, environment);
		assertTrue(result1.isPresent());
		assertEquals("{\"key\": \"val\"}", result1.get());

		// Second call (Cache Hit)
		Optional<String> result2 = gateway.findConfigJson(providerCode, environment);
		assertTrue(result2.isPresent());
		assertEquals("{\"key\": \"val\"}", result2.get());

		// Verify only 1 database hit due to cache
		verify(providerRepo, times(1)).findByCode(providerCode);
		verify(configRepo, times(1)).findTopByProviderIdAndEnvironmentIgnoreCaseOrderByVersionDesc(any(), any());
	}

	@Test
	@DisplayName("DDT: Find Config JSON - Provider Not Found")
	void findConfigJson_ProviderNotFound() {
		when(providerRepo.findByCode("INVALID")).thenReturn(Optional.empty());

		Optional<String> result = gateway.findConfigJson("INVALID", "PRODUCTION");
		assertFalse(result.isPresent(), "Should return empty if provider not found");
	}

	@Test
	@DisplayName("DDT: Cache Refresh Logic")
	void refresh_ClearsCache() {
		UUID providerId = UUID.randomUUID();
		String providerCode = "PROV1";

		ServiceProviderEntity provider = mock(ServiceProviderEntity.class);
		when(provider.getId()).thenReturn(providerId);
		when(providerRepo.findByCode(providerCode)).thenReturn(Optional.of(provider));

		ServiceProviderConfigEntity configEntity = mock(ServiceProviderConfigEntity.class);
		when(configEntity.getConfigJson()).thenReturn("{}");
		when(configRepo.findTopByProviderIdAndEnvironmentIgnoreCaseOrderByVersionDesc(any(), any()))
				.thenReturn(Optional.of(configEntity));

		// Populate cache
		gateway.findConfigJson(providerCode, "PRODUCTION");
		verify(configRepo, times(1)).findTopByProviderIdAndEnvironmentIgnoreCaseOrderByVersionDesc(any(), any());

		// Refresh
		gateway.refresh();

		// Next call should be miss again
		gateway.findConfigJson(providerCode, "PRODUCTION");
		verify(configRepo, times(2)).findTopByProviderIdAndEnvironmentIgnoreCaseOrderByVersionDesc(any(), any());
	}
}
