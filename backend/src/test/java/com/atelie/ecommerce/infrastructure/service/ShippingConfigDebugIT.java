package com.atelie.ecommerce.infrastructure.service;

import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderConfigRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("dev")
public class ShippingConfigDebugIT {

    @Autowired
    private JpaServiceProviderRepository providerRepo;

    @Autowired
    private JpaServiceProviderConfigRepository configRepo;

    @Test
    void debugConfigs() {
        System.out.println("\n=== DEBUG SHIPPING CONFIGS ===");
        providerRepo.findAll().stream()
            .filter(p -> p.getServiceType().toString().equals("SHIPPING"))
            .forEach(p -> {
                System.out.println("Provedor: " + p.getName() + " | Code: " + p.getCode() + " | Enabled: " + p.getEnabled());
                configRepo.findAll().stream()
                    .filter(c -> c.getProviderId().equals(p.getId()))
                    .forEach(c -> {
                        System.out.println("  -> Env: [" + c.getEnvironment() + "] | Active: " + c.isActive() + " | Version: " + c.getVersion());
                        System.out.println("     JSON: " + c.getConfigJson());
                    });
            });
        System.out.println("==============================\n");
    }
}
