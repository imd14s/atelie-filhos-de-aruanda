package com.atelie.ecommerce.infrastructure.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.atelie.ecommerce.domain.provider.RuleMatcher;
import com.atelie.ecommerce.domain.service.engine.ServiceEngine;
import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.atelie.ecommerce.domain.service.port.ServiceProviderGateway;
import com.atelie.ecommerce.domain.service.port.ServiceRoutingRuleGateway;
import com.atelie.ecommerce.infrastructure.serviceengine.DriverRegistry;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceOrchestrator;

/**
 * DDT: ServiceEngineConfigDDTTest Matriz de dados para validação de configuração do mecanismo de serviço.
 */
@DisplayName("DDT: ServiceEngineConfig - Matriz de Configuração")
class ServiceEngineConfigDDTTest {

	private final ServiceEngineConfig config = new ServiceEngineConfig();

	@Test
	@DisplayName("DDT: Engine Configuration Bean Creation")
	void engineConfig_Load() {
		// Verify RuleMatcher bean
		RuleMatcher ruleMatcher = config.ruleMatcher();
		assertNotNull(ruleMatcher, "RuleMatcher bean should not be null");

		// Verify DriverRegistry bean
		DriverRegistry driverRegistry = config.driverRegistry(List.of());
		assertNotNull(driverRegistry, "DriverRegistry bean should not be null");

		// Verify ServiceEngine bean
		ServiceEngine engine = config.domainServiceEngine(
				mock(ServiceProviderGateway.class),
				mock(ServiceRoutingRuleGateway.class),
				ruleMatcher);
		assertNotNull(engine, "ServiceEngine bean should not be null");

		// Verify ServiceOrchestrator bean
		ServiceOrchestrator orchestrator = config.serviceOrchestrator(
				engine,
				mock(ServiceProviderConfigGateway.class),
				driverRegistry);
		assertNotNull(orchestrator, "ServiceOrchestrator bean should not be null");
	}
}
