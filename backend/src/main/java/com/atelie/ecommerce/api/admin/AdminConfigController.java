package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.admin.dto.SystemConfigRequestDTO;
import com.atelie.ecommerce.api.common.exception.BusinessException;
import com.atelie.ecommerce.application.service.config.SystemConfigService;
import com.atelie.ecommerce.domain.common.event.EntityChangedEvent;
import com.atelie.ecommerce.domain.config.SystemConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controller administrativo para gestão de configurações do sistema.
 * Alinhado com a Fase 3 da Auditoria: Professionalização de Erros e Tipagem.
 */
@RestController
@RequestMapping("/api/admin/configs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminConfigController {

    private final SystemConfigService service;
    private final ApplicationEventPublisher eventPublisher;

    @GetMapping
    public List<SystemConfig> listAll() {
        return service.listAll();
    }

    @PostMapping
    public ResponseEntity<SystemConfigRequestDTO> upsert(@RequestBody SystemConfigRequestDTO dto) {
        if (dto.configKey() == null || dto.configKey().trim().isEmpty()) {
            throw new BusinessException("A chave da configuração (configKey) é obrigatória.");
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
