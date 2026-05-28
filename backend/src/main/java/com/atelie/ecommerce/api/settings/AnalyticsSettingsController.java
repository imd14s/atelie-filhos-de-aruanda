package com.atelie.ecommerce.api.settings;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.service.config.SystemConfigService;
import com.atelie.ecommerce.domain.config.SystemConfig;

@RestController
@RequestMapping("/api/settings/analytics")
@PreAuthorize("hasRole('ADMIN')")
public class AnalyticsSettingsController {

	private final SystemConfigService systemConfigService;

	public AnalyticsSettingsController(SystemConfigService systemConfigService) {
		this.systemConfigService = systemConfigService;
	}

	@GetMapping
	public List<SystemConfig> getAnalyticsConfig() {
		return systemConfigService.getAllCurrentSystemConfigsAsList();
	}
}
