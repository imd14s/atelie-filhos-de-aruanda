package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.gateway.AbandonedCartGateway;
import com.atelie.ecommerce.domain.marketing.model.AbandonedCartConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;

@Service
@RequiredArgsConstructor
public class AbandonedCartService {

    private final AbandonedCartGateway gateway;

    @Transactional(readOnly = true)
    public AbandonedCartConfig getConfig() {
        return gateway.findFirst().orElseGet(() -> 
            AbandonedCartConfig.builder()
                    .enabled(false)
                    .triggers(new ArrayList<>())
                    .build()
        );
    }

    @Transactional
    public AbandonedCartConfig updateConfig(AbandonedCartConfig domain) {
        gateway.deleteAll(); // Singleton approach maintained as per original service
        return gateway.save(domain);
    }
}
