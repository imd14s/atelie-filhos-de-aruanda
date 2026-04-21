package com.atelie.ecommerce.application.service.config;

import com.atelie.ecommerce.domain.config.SystemConfig;
import com.atelie.ecommerce.domain.config.SystemConfigGateway;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class DynamicConfigService {

    public static final String CACHE_TTL_SECONDS_KEY = "CACHE_TTL_SECONDS";

    private final SystemConfigGateway gateway;
    private final Environment environment;

    public DynamicConfigService(SystemConfigGateway gateway, Environment environment) {
        this.gateway = gateway;
        this.environment = environment;
    }

    public String getString(String key) {
        String configValue = gateway.findByKey(key)
                .map(SystemConfig::value)
                .orElse(null);

        if (configValue == null) {
            configValue = environment.getProperty(key);
        }
        return configValue;
    }

    public String requireString(String key) {
        String configValue = getString(key);
        if (configValue == null)
            throw new IllegalStateException("Config ausente (banco e ENV): " + key);
        return configValue;
    }

    public boolean requireBoolean(String key) {
        return Boolean.parseBoolean(requireString(key));
    }

    public boolean containsKey(String key) {
        return gateway.findByKey(key).isPresent() || environment.containsProperty(key);
    }

    public void refresh() {
        log.debug("A atualização manual de configurações não é mais necessária (Spring Cache ativo).");
    }

    public String getValue(String key, String defaultValue) {
        String configValue = getString(key);
        return configValue != null ? configValue : defaultValue;
    }

    public long getLong(String key, long defaultValue) {
        String configValue = getString(key);
        if (configValue == null)
            return defaultValue;
        try {
            return Long.parseLong(configValue);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        String configValue = getString(key);
        if (configValue == null) return defaultValue;
        return Boolean.parseBoolean(configValue);
    }

    @SuppressWarnings("unchecked")
    public <K, V> java.util.Map<K, V> getMap(String key, java.util.Map<K, V> defaultValue) {
        return defaultValue;
    }
}