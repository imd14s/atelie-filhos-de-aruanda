package com.atelie.ecommerce.domain.service.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.service.model.ServiceProviderConfig;

public interface ServiceProviderConfigGateway {
	Optional<String> findConfigJson(String providerCode, String environment);

	// Admin methods
	List<ServiceProviderConfig> findAll();

	Page<ServiceProviderConfig> findAll(Pageable pageable);

	Optional<ServiceProviderConfig> findTopByProviderIdAndEnvironmentOrderByVersionDesc(UUID providerId,
			String environment);

	ServiceProviderConfig saveConfig(ServiceProviderConfig config);

	ServiceProviderConfig saveEntity(ServiceProviderConfig config);

	// Novo contrato para invalidar cache
	void refresh();
}
