package com.atelie.ecommerce.infrastructure.service.webhook;


import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import com.atelie.ecommerce.domain.service.model.ServiceType;
/**
 * Driver Único para qualquer integração via Webhook.
 * Identificado no banco pela driver_key 'universal.webhook'.
 */
@Component
public class UniversalWebhookDriver extends GenericWebhookDriver {

    public UniversalWebhookDriver(RestTemplate restTemplate) {
        super(restTemplate);
    }

    @Override
    public String driverKey() {
        return "universal.webhook";
    }

    @Override
    public ServiceType serviceType() {
        // Vinculado ao tipo genérico, mas atende a qualquer chamado pelo Orchestrator via driver_key
        return ServiceType.GENERIC;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> request, Map<String, Object> config) {
        return super.execute(request, config);
    }
}
