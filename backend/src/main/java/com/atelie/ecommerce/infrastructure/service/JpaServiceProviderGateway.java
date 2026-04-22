package com.atelie.ecommerce.infrastructure.service;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.service.model.ServiceProvider;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.domain.service.port.ServiceProviderGateway;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.mapper.ServiceProviderPersistenceMapper;

@Component
public class JpaServiceProviderGateway extends BaseCachingGateway implements ServiceProviderGateway {
	private final JpaServiceProviderRepository repository;
	private final ServiceProviderPersistenceMapper mapper;

	public JpaServiceProviderGateway(JpaServiceProviderRepository repository, DynamicConfigService configService,
			Clock clock, ServiceProviderPersistenceMapper mapper) {
		super(configService, clock);
		this.repository = repository;
		this.mapper = mapper;
	}

	@Override
	@SuppressWarnings("unchecked")
	public List<ServiceProvider> findEnabledByTypeOrdered(ServiceType type) {
		checkCache();
		return (List<ServiceProvider>) genericCache.computeIfAbsent("LIST_" + type, keyString -> repository
				.findByServiceTypeAndEnabledOrderByPriorityAsc(type, true).stream().map(mapper::toDomain).toList());
	}

	@Override
	public List<ServiceProvider> findAllByEnabled(Boolean enabled) {
		if (enabled != null) {
			return repository.findByEnabledOrderByPriorityAsc(enabled).stream().map(mapper::toDomain).toList();
		}
		return repository.findAll().stream().map(mapper::toDomain).toList();
	}

	@Override
	public Page<ServiceProvider> findAll(Pageable pageable) {
		return repository.findAll(pageable).map(mapper::toDomain);
	}

	@Override
	public Optional<ServiceProvider> findById(UUID providerId) {
		return repository.findById(providerId).map(mapper::toDomain);
	}

	@Override
	public Optional<ServiceProvider> findByCode(String code) {
		return repository.findByCode(code).map(mapper::toDomain);
	}

	@Override
	public Optional<ServiceProvider> findByCode(ServiceType type, String code) {
		return repository.findByServiceTypeAndCode(type, code).map(mapper::toDomain);
	}

	@Override
	@Transactional
	public ServiceProvider saveEntity(ServiceProvider provider) {
		var entity = mapper.toEntity(provider);
		var saved = repository.save(entity);
		refresh();
		return mapper.toDomain(saved);
	}

	@Override
	@Transactional
	public void deleteById(UUID providerId) {
		repository.deleteById(providerId);
		refresh();
	}

	@Override
	public void refresh() {
		super.refresh();
	}
}
