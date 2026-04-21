package com.atelie.ecommerce.api.settings;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.service.config.SystemConfigService;
import com.atelie.ecommerce.application.service.config.dto.AnalyticsConfigResponse;
import com.atelie.ecommerce.domain.config.SystemConfig;





@RestController
@RequestMapping("/api/settings/analytics")
public class AnalyticsSettingsController {

    private final SystemConfigService systemConfigService;

    public AnalyticsSettingsController(SystemConfigService systemConfigService) {
        this.systemConfigService = systemConfigService;
    }

    @GetMapping
    public AnalyticsConfigResponse getAnalyticsConfig() {
        // Fonte da Verdade: Usar o método renomeado para evitar colisões
        List<SystemConfig> configs = systemConfigService.getAllCurrentSystemConfigsAsList();
        return AnalyticsConfigResponse.fromDomain(configs);
    }
}
