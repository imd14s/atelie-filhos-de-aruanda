package com.atelie.ecommerce.api.admin;
 
import com.atelie.ecommerce.api.admin.dto.SystemConfigRequestDTO;
import com.atelie.ecommerce.api.admin.dto.SystemConfigResponse;
import com.atelie.ecommerce.application.service.config.SystemConfigService;
import com.atelie.ecommerce.domain.common.event.EntityChangedEvent;
import com.atelie.ecommerce.domain.config.SystemConfig;
import com.atelie.ecommerce.domain.exception.BusinessException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
 
import java.util.List;
import java.util.stream.Collectors;
 
/**
 * Controller administrativo para gestão de configurações do sistema.
 */
@RestController
@RequestMapping("/api/admin/configs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminConfigController {
 
    private final SystemConfigService systemConfigService;
    private final ApplicationEventPublisher eventPublisher;
 
    @GetMapping
    public List<SystemConfigResponse> list() {
        return systemConfigService.findAllConfigs().stream()
                .map(config -> new SystemConfigResponse(config.key(), config.value()))
                .map(config -> {
                    String key = config.key();
                    String value = config.value();
                    return new SystemConfigResponse(key, value);
                })
                .collect(Collectors.toList());
    }
 
    @PostMapping
    public ResponseEntity<SystemConfigResponse> upsert(@Valid @RequestBody SystemConfigRequestDTO dto) {
        if (dto.configKey() == null || dto.configKey().trim().isEmpty()) {
            throw new BusinessException("A chave da configuração (configKey) é obrigatória.");
        }
        systemConfigService.upsert(dto.configKey(), dto.configValue());
        
        SystemConfig config = new SystemConfig(dto.configKey(), dto.configValue());
        eventPublisher.publishEvent(new EntityChangedEvent(this, "SYSTEM_CONFIG"));
        
        return ResponseEntity.ok(SystemConfigResponse.fromDomain(config));
    }
 
    @DeleteMapping("/{key}")
    public ResponseEntity<Void> delete(@PathVariable String key) {
        systemConfigService.delete(key);
        eventPublisher.publishEvent(new EntityChangedEvent(this, "SYSTEM_CONFIG"));
        return ResponseEntity.noContent().build();
    }
}
