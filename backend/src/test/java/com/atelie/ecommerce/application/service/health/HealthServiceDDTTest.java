package com.atelie.ecommerce.application.service.health;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HealthServiceDDTTest {

    private final HealthService service = new HealthService();

    @Test
    void getStatus_Default_ReturnsOk() {
        String status = service.getStatus();

        assertEquals("OK", status);
    }
}