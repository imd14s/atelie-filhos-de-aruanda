package com.atelie.ecommerce.domain.config;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface SystemConfigGateway {

    List<SystemConfig> findAll();

    Page<SystemConfig> findAll(Pageable pageable);

    Optional<SystemConfig> findByKey(String key);

    void save(SystemConfig config);

    void deleteByKey(String key);
}
