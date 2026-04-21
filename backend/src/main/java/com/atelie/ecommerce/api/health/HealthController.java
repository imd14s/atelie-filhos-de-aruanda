package com.atelie.ecommerce.api.health;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.service.health.HealthService;





/**
 * HealthController.
 *
 * Endpoint de healthcheck da API.
 * Padrão produção:
 * - Endpoint oficial: /api/health
 */
@RestController
public class HealthController {


    private final HealthService healthService;

    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    /**
     * Endpoint oficial (produção).
     *
     * @return status textual (ex.: "OK")
     */
    @GetMapping(value = "/api/health")
    public ResponseEntity<String> apiHealth() {
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_PLAIN)
                .body(healthService.getStatus());
    }

}
