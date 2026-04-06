package com.atelie.ecommerce.domain.config;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface SystemConfigGateway {

    List<SystemConfig> findAll();

    Page<SystemConfig> findAll(Pageable pageable);

    java.util.Optional<SystemConfig> findByKey(String key);

    void save(SystemConfig config);

    void deleteByKey(String key);
}
