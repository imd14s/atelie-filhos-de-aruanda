package com.atelie.ecommerce.infrastructure.service;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderConfigRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class JpaServiceProviderConfigGateway implements ServiceProviderConfigGateway {

    private static final Logger log = LoggerFactory.getLogger(JpaServiceProviderConfigGateway.class);

    private final JpaServiceProviderRepository providerRepo;
    private final JpaServiceProviderConfigRepository configRepo;
    private final DynamicConfigService dynamicConfigService;
    private final Clock clock;

    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private LocalDateTime lastUpdate = LocalDateTime.MIN;

    public JpaServiceProviderConfigGateway(
            JpaServiceProviderRepository providerRepo,
            JpaServiceProviderConfigRepository configRepo,
            DynamicConfigService dynamicConfigService,
            Clock clock
    ) {
        this.providerRepo = providerRepo;
        this.configRepo = configRepo;
        this.dynamicConfigService = dynamicConfigService;
        this.clock = clock;
    }

    private long ttlSeconds() {
        return dynamicConfigService.getLong(DynamicConfigService.CACHE_TTL_SECONDS_KEY, 300);
    }

    private void checkCache() {
        if (lastUpdate.equals(LocalDateTime.MIN)) return;
        if (LocalDateTime.now(clock).isAfter(lastUpdate.plusSeconds(ttlSeconds()))) {
            refresh();
        }
    }

    @Override
    public Optional<String> findConfigJson(String providerCode, String environment) {
        checkCache();

        String envSearch = environment;
        // Falls back to PRODUCTION if requested environment is dev/development
        if ("dev".equalsIgnoreCase(environment) || "development".equalsIgnoreCase(environment)) {
            envSearch = "PRODUCTION";
        }

        String key = providerCode + ":" + envSearch.toUpperCase();
        if (cache.containsKey(key)) {
            log.debug("[DEBUG] Cache hit para {}. JSON length: {}", key, cache.get(key).length());
            return Optional.of(cache.get(key));
        }

        log.debug("[DEBUG] Cache miss para {}. Buscando no banco...", key);
        UUID providerId = providerRepo.findByCode(providerCode).map(p -> p.getId()).orElse(null);
        if (providerId == null) {
            log.warn("[DEBUG] Provedor não encontrado para código: {}", providerCode);
            return Optional.empty();
        }

        Optional<String> json = configRepo
                .findTopByProviderIdAndEnvironmentIgnoreCaseOrderByVersionDesc(providerId, envSearch)
                .map(c -> c.getConfigJson());

        if (json.isPresent()) {
            log.info("[DEBUG] Config encontrada para {} (Versão: {}).", providerCode, configRepo.findTopByProviderIdAndEnvironmentIgnoreCaseOrderByVersionDesc(providerId, envSearch).map(c -> c.getVersion()).orElse(0));
        } else {
            log.warn("[DEBUG] Nenhuma config encontrada para {} (ID: {}) no ambiente {}", providerCode, providerId, environment);
        }

        json.ifPresent(j -> cache.put(key, j));
        if (lastUpdate.equals(LocalDateTime.MIN)) lastUpdate = LocalDateTime.now(clock);
        return json;
    }

    @Override
    public void refresh() {
        cache.clear();
        lastUpdate = LocalDateTime.now(clock);
        log.info("ServiceProviderConfig cache cleared.");
    }

    @Override
    public java.util.List<com.atelie.ecommerce.domain.service.model.ServiceProviderConfig> findAll() {
        return configRepo.findAll().stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public Page<com.atelie.ecommerce.domain.service.model.ServiceProviderConfig> findAll(Pageable pageable) {
        return configRepo.findAll(pageable).map(this::toDomain);
    }

    @Override
    public Optional<com.atelie.ecommerce.domain.service.model.ServiceProviderConfig> findTopByProviderIdAndEnvironmentOrderByVersionDesc(UUID providerId, String environment) {
        return configRepo.findTopByProviderIdAndEnvironmentOrderByVersionDesc(providerId, environment)
                .map(this::toDomain);
    }

    @Override
    public com.atelie.ecommerce.domain.service.model.ServiceProviderConfig save(com.atelie.ecommerce.domain.service.model.ServiceProviderConfig config) {
        com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderConfigEntity entity = new com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderConfigEntity();
        if (config.getId() != null) {
            entity = configRepo.findById(config.getId()).orElse(entity);
        }
        
        entity.setId(config.getId() != null ? config.getId() : UUID.randomUUID());
        entity.setProviderId(config.getProviderId());
        entity.setEnvironment(config.getEnvironment());
        entity.setVersion(config.getVersion());
        entity.setActive(config.isActive());
        entity.setProviderCode(config.getProviderCode());
        entity.setSecretsRef(config.getSecretsRef());
        entity.setConfigJson(config.getConfigJson());
        entity.setUpdatedAt(config.getUpdatedAt());

        return toDomain(configRepo.save(entity));
    }

    private com.atelie.ecommerce.domain.service.model.ServiceProviderConfig toDomain(com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderConfigEntity entity) {
        if (entity == null) return null;
        return com.atelie.ecommerce.domain.service.model.ServiceProviderConfig.builder()
                .id(entity.getId())
                .providerId(entity.getProviderId())
                .environment(entity.getEnvironment())
                .version(entity.getVersion())
                .active(entity.isActive())
                .providerCode(entity.getProviderCode())
                .secretsRef(entity.getSecretsRef())
                .configJson(entity.getConfigJson())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
