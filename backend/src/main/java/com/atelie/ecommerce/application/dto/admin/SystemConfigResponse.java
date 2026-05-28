package com.atelie.ecommerce.application.dto.admin;

import com.atelie.ecommerce.domain.config.SystemConfig;

/**
 * DTO de resposta para configurações do sistema. Alinhado com o modelo de
 * domínio simplificado.
 */
public record SystemConfigResponse(String configKey, String value) {
	public static SystemConfigResponse fromDomain(SystemConfig domain) {
		if (domain == null)
			return null;
		return new SystemConfigResponse(domain.configKey(), domain.value());
	}
}
