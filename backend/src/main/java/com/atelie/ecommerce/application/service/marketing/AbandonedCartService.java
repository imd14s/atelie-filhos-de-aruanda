package com.atelie.ecommerce.application.service.marketing;

import java.util.ArrayList;

import com.atelie.ecommerce.domain.marketing.gateway.AbandonedCartGateway;
import com.atelie.ecommerce.domain.marketing.model.AbandonedCartConfig;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AbandonedCartService {

    private final AbandonedCartGateway gateway;

    public AbandonedCartService(AbandonedCartGateway gateway) {
        this.gateway = gateway;
    }

    @Transactional(readOnly = true)
    public AbandonedCartConfig getConfig() {
        return gateway.findFirst().orElseGet(() -> {
            AbandonedCartConfig config = new AbandonedCartConfig();
            config.setEnabled(false);
            config.setTriggers(new ArrayList<>());
            return config;
        });
    }

    @Transactional
    public AbandonedCartConfig updateConfig(AbandonedCartConfig domain) {
        gateway.deleteAll(); // Singleton approach maintained as per original service
        return gateway.save(domain);
    }
}
