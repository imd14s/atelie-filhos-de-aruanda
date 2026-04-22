package com.atelie.ecommerce.application.service.config;


import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import com.atelie.ecommerce.domain.config.SystemConfig;
import com.atelie.ecommerce.domain.config.SystemConfigGateway;
import lombok.extern.slf4j.Slf4j;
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

    public String getString(String configKey) {
        String configValue = gateway.findByKey(configKey)
                .map(SystemConfig::value)
                .orElse(null);

        if (configValue == null) {
            configValue = environment.getProperty(configKey);
        }
        return configValue;
    }

    public String requireString(String configKey) {
        String configValue = getString(configKey);
        if (configValue == null)
            throw new IllegalStateException("Config ausente (banco e ENV): " + configKey);
        return configValue;
    }

    public boolean requireBoolean(String configKey) {
        return Boolean.parseBoolean(requireString(configKey));
    }

    public boolean containsKey(String configKey) {
        return gateway.findByKey(configKey).isPresent() || environment.containsProperty(configKey);
    }

    public void refresh() {
        log.debug("A atualização manual de configurações não é mais necessária (Spring Cache ativo).");
    }

    public String getValue(String configKey, String defaultValue) {
        String configValue = getString(configKey);
        return configValue != null ? configValue : defaultValue;
    }

    public long getLong(String configKey, long defaultValue) {
        String configValue = getString(configKey);
        if (configValue == null)
            return defaultValue;
        try {
            return Long.parseLong(configValue);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public boolean getBoolean(String configKey, boolean defaultValue) {
        String configValue = getString(configKey);
        if (configValue == null) return defaultValue;
        return Boolean.parseBoolean(configValue);
    }

    @SuppressWarnings("unchecked")
    public <K, V> java.util.Map<K, V> getMap(String configKey, java.util.Map<K, V> defaultValue) {
        return defaultValue;
    }
}