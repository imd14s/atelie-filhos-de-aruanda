package com.atelie.ecommerce.api.admin;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.admin.SystemConfigRequestDTO;
import com.atelie.ecommerce.application.dto.admin.SystemConfigResponse;
import com.atelie.ecommerce.application.service.config.SystemConfigService;
import com.atelie.ecommerce.domain.common.event.EntityChangedEvent;
import com.atelie.ecommerce.domain.config.SystemConfig;
import com.atelie.ecommerce.domain.exception.BusinessException;

/** Controller administrativo para gestão de configurações do sistema. */
@RestController
@RequestMapping("/api/admin/configs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminConfigController {

	private final SystemConfigService systemConfigService;
	private final ApplicationEventPublisher eventPublisher;

	@GetMapping
	public Page<SystemConfigResponse> listAll(Pageable pageable) {
		return systemConfigService.getAllCurrentSystemConfigsAsPage(pageable)
				.map(config -> new SystemConfigResponse(config.configKey(), config.value()));
	}

	@PostMapping
	public ResponseEntity<SystemConfigResponse> upsert(@Valid @RequestBody SystemConfigRequestDTO configRequest) {
		if (configRequest.configKey() == null || configRequest.configKey().trim().isEmpty()) {
			throw new BusinessException("A chave da configuração (configKey) é obrigatória.");
		}
		systemConfigService.upsert(configRequest.configKey(), configRequest.configValue());

		SystemConfig config = new SystemConfig(configRequest.configKey(), configRequest.configValue());
		eventPublisher.publishEvent(new EntityChangedEvent(this, "SYSTEM_CONFIG"));

		return ResponseEntity.ok(SystemConfigResponse.fromDomain(config));
	}

	@DeleteMapping("/{key}")
	public ResponseEntity<Void> delete(@PathVariable("key") String configKey) {
		systemConfigService.delete(configKey);
		eventPublisher.publishEvent(new EntityChangedEvent(this, "SYSTEM_CONFIG"));
		return ResponseEntity.noContent().build();
	}
}
