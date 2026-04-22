package com.atelie.ecommerce.infrastructure.persistence.config;

import java.util.List;
import java.util.Optional;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.domain.config.SystemConfig;
import com.atelie.ecommerce.domain.config.SystemConfigGateway;

/**
 * JpaSystemConfigGateway.
 *
 * <p>
 * Adapter de infraestrutura que lê configs via JPA e expõe para o domínio
 * através do SystemConfigGateway.
 */
@Repository
public class JpaSystemConfigGateway implements SystemConfigGateway {

	private final JpaSystemConfigRepository repository;

	public JpaSystemConfigGateway(JpaSystemConfigRepository repository) {
		this.repository = repository;
	}

	@Override
	public List<SystemConfig> findAll() {
		return repository.findAll().stream().filter(entity -> entity.getConfigKey() != null)
				.map(entity -> new SystemConfig(entity.getConfigKey(), entity.getConfigValue())).toList();
	}

	@Override
	public Page<SystemConfig> findAll(Pageable pageable) {
		return repository.findAll(pageable).map(entity -> new SystemConfig(entity.getConfigKey(), entity.getConfigValue()));
	}

    @Override
    @Cacheable(value = "systemConfigs", key = "#configKey")
    public Optional<SystemConfig> findByKey(String configKey) {
        return repository.findById(configKey).map(entity -> new SystemConfig(entity.getConfigKey(), entity.getConfigValue()));
    }

	@Override
	@CacheEvict(value = "systemConfigs", key = "#config.configKey()")
	public void saveEntity(SystemConfig config) {
		SystemConfigEntity entity = SystemConfigEntity.builder().configKey(config.configKey())
				.configValue(config.value()).build();
		repository.save(entity);
	}

    @Override
    @CacheEvict(value = "systemConfigs", key = "#configKey")
    public void deleteByKey(String configKey) {
        repository.deleteById(configKey);
    }
}
