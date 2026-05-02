package com.atelie.ecommerce.infrastructure.serviceengine;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.atelie.ecommerce.domain.service.model.ServiceType;

/**
 * DDT: DriverRegistryDDTTest Matriz de dados para validação de registro de drivers.
 */
@DisplayName("DDT: DriverRegistry - Matriz de Registro de Drivers")
class DriverRegistryDDTTest {

	static Stream<Arguments> driverRegistrationCases() {
		return Stream.of(
				Arguments.of("payment-mp", ServiceType.PAYMENT, "Mercado Pago"),
				Arguments.of("shipping-me", ServiceType.SHIPPING, "Melhor Envio"),
				Arguments.of("generic-hook", ServiceType.GENERIC, "Generic Webhook"));
	}

	@ParameterizedTest(name = "[{index}] {2}")
	@MethodSource("driverRegistrationCases")
	@DisplayName("DDT: Driver Registration and Lookup")
	void driverRegistry_Registration(String key, ServiceType type, String name) {
		ServiceDriver mockDriver = mock(ServiceDriver.class);
		when(mockDriver.driverKey()).thenReturn(key);
		when(mockDriver.serviceType()).thenReturn(type);

		DriverRegistry registry = new DriverRegistry(List.of(mockDriver));

		Optional<ServiceDriver> found = registry.findByDriverKey(key);
		assertTrue(found.isPresent(), "Driver should be found by key: " + key);
		assertEquals(key, found.get().driverKey());
		assertEquals(type, found.get().serviceType());
	}

	@Test
	@DisplayName("DDT: Driver Lookup - Non Existing")
	void driverRegistry_Lookup_NonExisting() {
		DriverRegistry registry = new DriverRegistry(List.of());
		Optional<ServiceDriver> found = registry.findByDriverKey("non-existing");
		assertFalse(found.isPresent(), "Should not find non-existing driver");
	}

	/** Teste de invariante: Drivers devem ser únicos por tipo. */
	@Test
	@DisplayName("DDT: Invariant - Unique Drivers Per Key")
	void invariant_UniqueDriversPerKey() {
		ServiceDriver driver1 = mock(ServiceDriver.class);
		when(driver1.driverKey()).thenReturn("duplicate-key");

		ServiceDriver driver2 = mock(ServiceDriver.class);
		when(driver2.driverKey()).thenReturn("duplicate-key");

		// Registry uses a Map, so the last one in the list wins
		DriverRegistry registry = new DriverRegistry(List.of(driver1, driver2));

		Optional<ServiceDriver> found = registry.findByDriverKey("duplicate-key");
		assertTrue(found.isPresent());
		assertEquals(driver2, found.get(), "The last driver registered with the same key should win");
	}
}
