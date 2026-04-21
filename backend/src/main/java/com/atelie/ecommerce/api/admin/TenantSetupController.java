package com.atelie.ecommerce.api.admin;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.atelie.ecommerce.application.dto.admin.TenantSetupRequestDTO;
import com.atelie.ecommerce.application.dto.admin.TenantSetupResponseDTO;






/**
 * Controller for tenant setup wizard.
 * Handles initial store configuration.
 */
@RestController
@RequestMapping("/api/admin/tenant-setup")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class TenantSetupController {

    private static UUID currentTenantId = UUID.randomUUID();
    private static boolean setupComplete = false;

    /**
     * Get current tenant setup status.
     */
    @GetMapping
    public ResponseEntity<TenantSetupResponseDTO> getSetupStatus() {
        TenantSetupResponseDTO response = new TenantSetupResponseDTO(
            currentTenantId,
            "Minha Loja",
            "Loja virtual",
            "Rua Principal, 100",
            "São Paulo",
            "(11) 99999-9999",
            null,
            setupComplete,
            LocalDateTime.now().minusDays(30),
            LocalDateTime.now()
        );
        return ResponseEntity.ok(response);
    }

    /**
     * Save/update tenant setup configuration.
     */
    @PostMapping
    public ResponseEntity<TenantSetupResponseDTO> saveSetup(
            @Valid @RequestBody TenantSetupRequestDTO request) {
        
        TenantSetupResponseDTO response = new TenantSetupResponseDTO(
            currentTenantId,
            request.name(),
            request.description(),
            request.address(),
            request.city(),
            request.phone(),
            request.logoUrl(),
            true,
            LocalDateTime.now().minusDays(30),
            LocalDateTime.now()
        );
        
        setupComplete = true;
        
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Update tenant setup configuration.
     */
    @PutMapping
    public ResponseEntity<TenantSetupResponseDTO> updateSetup(
            @Valid @RequestBody TenantSetupRequestDTO request) {
        
        TenantSetupResponseDTO response = new TenantSetupResponseDTO(
            currentTenantId,
            request.name(),
            request.description(),
            request.address(),
            request.city(),
            request.phone(),
            request.logoUrl(),
            true,
            LocalDateTime.now().minusDays(30),
            LocalDateTime.now()
        );
        
        return ResponseEntity.ok(response);
    }

    /**
     * Validate setup status (check if initial setup is complete).
     */
    @GetMapping("/validate")
    public ResponseEntity<SetupValidationResponse> validateSetup() {
        return ResponseEntity.ok(new SetupValidationResponse(setupComplete));
    }

    public record SetupValidationResponse(boolean complete) {}
}