package com.atelie.ecommerce.application.service.health;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class HealthServiceDDTTest {

	private final HealthService service = new HealthService();

	@Test
	void getStatus_Default_ReturnsOk() {
		String status = service.getStatus();

		assertEquals("OK", status);
	}
}
