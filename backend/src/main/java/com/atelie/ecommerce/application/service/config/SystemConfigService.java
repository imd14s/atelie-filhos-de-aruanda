package com.atelie.ecommerce.application.service.config;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import com.atelie.ecommerce.domain.config.SystemConfig;
import com.atelie.ecommerce.domain.config.SystemConfigGateway;

@Service
public class SystemConfigService {

    private final SystemConfigGateway gateway;

    public SystemConfigService(SystemConfigGateway gateway) {
        this.gateway = gateway;
    }

    public List<SystemConfig> getAllCurrentSystemConfigsAsList() {
        return gateway.findAll();
    }

    public Page<SystemConfig> getAllCurrentSystemConfigsAsPage(Pageable pageable) {
        return gateway.findAll(pageable);
    }

    public Optional<SystemConfig> findByKey(String key) {
        return gateway.findByKey(key);
    }

    public void upsert(String key, String value) {
        SystemConfig config = new SystemConfig(key, value);
        gateway.save(config);
    }

    public void delete(String key) {
        gateway.deleteByKey(key);
    }
}
