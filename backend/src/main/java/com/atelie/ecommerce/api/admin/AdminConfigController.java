package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.service.config.SystemConfigService;
import com.atelie.ecommerce.domain.common.event.EntityChangedEvent;
import com.atelie.ecommerce.domain.config.SystemConfig;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/admin/configs")
@PreAuthorize("hasRole('ADMIN')")
public class AdminConfigController {

    private final SystemConfigService service;
    private final ApplicationEventPublisher eventPublisher;

    public AdminConfigController(SystemConfigService service, ApplicationEventPublisher eventPublisher) {
        this.service = service;
        this.eventPublisher = eventPublisher;
    }

    @GetMapping
    public List<SystemConfig> listAll() {
        return service.listAll();
    }

    @PostMapping
    public ResponseEntity<?> upsert(@RequestBody com.atelie.ecommerce.api.admin.dto.SystemConfigRequestDTO dto) {
        if (dto.configKey() == null || dto.configKey().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("configKey is required");
        }
        service.upsert(dto.configKey(), dto.configValue());
        eventPublisher.publishEvent(new EntityChangedEvent(this, "SYSTEM_CONFIG"));
        return ResponseEntity.ok(dto);
    }

    @DeleteMapping("/{key}")
    public ResponseEntity<Void> delete(@PathVariable String key) {
        service.delete(key);
        eventPublisher.publishEvent(new EntityChangedEvent(this, "SYSTEM_CONFIG"));
        return ResponseEntity.noContent().build();
    }
}
