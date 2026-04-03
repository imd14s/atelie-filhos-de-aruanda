package com.atelie.ecommerce.application.service.config;

import com.atelie.ecommerce.domain.service.model.ServiceProviderConfig;
import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServiceProviderConfigService {

    private final ServiceProviderConfigGateway gateway;

    @Transactional(readOnly = true)
    public List<ServiceProviderConfig> listAll() {
        return gateway.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<ServiceProviderConfig> getConfig(UUID providerId, String env) {
        return gateway.findTopByProviderIdAndEnvironmentOrderByVersionDesc(providerId, env);
    }

    @Transactional
    public ServiceProviderConfig upsert(UUID providerId, String environment, String providerCode, String secretsRef, String configJson) {
        Optional<ServiceProviderConfig> current = gateway.findTopByProviderIdAndEnvironmentOrderByVersionDesc(providerId, environment);

        ServiceProviderConfig config = ServiceProviderConfig.builder()
                .providerId(providerId)
                .environment(environment)
                .providerCode(providerCode)
                .secretsRef(secretsRef)
                .configJson(configJson)
                .version(current.map(c -> c.getVersion() + 1).orElse(1))
                .updatedAt(LocalDateTime.now())
                .active(true)
                .build();

        ServiceProviderConfig saved = gateway.save(config);

        // Limpeza de cache imediata
        gateway.refresh();

        return saved;
    }
}
