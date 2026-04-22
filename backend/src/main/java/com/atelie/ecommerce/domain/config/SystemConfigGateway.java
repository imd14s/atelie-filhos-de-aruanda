package com.atelie.ecommerce.domain.config;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface SystemConfigGateway {

	List<SystemConfig> findAll();

	Page<SystemConfig> findAll(Pageable pageable);

 Optional<SystemConfig> findByKey(String configKey);

 void deleteByKey(String configKey);

 void saveEntity(SystemConfig config);
}
