package com.atelie.ecommerce.api.admin;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.atelie.ecommerce.application.dto.common.CacheStatusResponse;
import com.atelie.ecommerce.domain.common.event.EntityChangedEvent;

@RestController
@RequestMapping("/api/admin/cache")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCacheController {

private final ApplicationEventPublisher eventPublisher;

public AdminCacheController(ApplicationEventPublisher eventPublisher) {
this.eventPublisher = eventPublisher;
}

    @PostMapping("/refresh")
    public ResponseEntity<CacheStatusResponse> refreshAll() {
        // Dispara um evento global que todos os Gateways entity o ConfigService ouvem
        eventPublisher.publishEvent(new EntityChangedEvent(this, "MANUAL_GLOBAL_REFRESH"));

        return ResponseEntity.ok(CacheStatusResponse.builder()
                .success(true)
                .message("Evento de atualização disparado para todos os listeners de cache.")
                .build());
    }
}
