package com.atelie.ecommerce.api.settings;
 
import com.atelie.ecommerce.api.common.dto.StatusUpdateRequest;
import com.atelie.ecommerce.api.settings.dto.InstallmentConfigResponse;
import com.atelie.ecommerce.api.settings.dto.PaymentConfigResponse;
import com.atelie.ecommerce.api.settings.dto.PaymentProviderRequest;
import com.atelie.ecommerce.api.settings.dto.PaymentProviderResponse;
import com.atelie.ecommerce.application.service.settings.PaymentSettingsService;
import com.atelie.ecommerce.domain.payment.model.InstallmentConfig;
import com.atelie.ecommerce.domain.payment.model.PaymentConfig;
import com.atelie.ecommerce.domain.payment.model.PaymentProvider;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
 
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
 
/**
 * Controller para gestão de configurações de pagamento.
 * Todos os endpoints requerem permissão de ADMIN.
 * Sensibiliza automaticamente campos confidenciais na resposta.
 */
@RestController
@RequestMapping("/api/settings/payment")
@PreAuthorize("hasRole('ADMIN')")
public class PaymentSettingsController {
 
    private final PaymentSettingsService paymentService;
 
    public PaymentSettingsController(PaymentSettingsService paymentService) {
        this.paymentService = paymentService;
    }
 
    /**
     * Lista todos os provedores de pagamento com campos sensíveis mascarados.
     */
    @GetMapping
    public ResponseEntity<List<PaymentProviderResponse>> getAll() {
        List<PaymentProviderResponse> responses = paymentService.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }
 
    /**
     * Atualiza um provedor de pagamento usando DTO profissional.
     */
    @PutMapping("/{id}")
    public ResponseEntity<PaymentProviderResponse> update(
            @PathVariable UUID id, 
            @Valid @RequestBody PaymentProviderRequest request) {
        
        PaymentProvider domain = PaymentProvider.builder()
                .name(request.name())
                .config(new PaymentConfig(
                        request.config().publicKey(),
                        request.config().accessToken(),
                        request.config().webhookSecret(),
                        request.config().sandbox()
                ))
                .installments(new InstallmentConfig(
                        request.installments().enabled(),
                        request.installments().maxInstallments(),
                        request.installments().freeInstallments(),
                        request.installments().minInstallmentAmount(),
                        request.installments().interestRate()
                ))
                .build();
 
        return paymentService.update(id, domain)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
 
    /**
     * Alterna o estado de ativação de um provedor de pagamento (toggle).
     */
    @PatchMapping("/{id}/status")
    public ResponseEntity<PaymentProviderResponse> toggle(
            @PathVariable UUID id, 
            @Valid @RequestBody StatusUpdateRequest payload) {
        return paymentService.toggle(id, payload.status())
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
 
    /**
     * Converte o PaymentProvider para DTO mascarando campos sensíveis e garantindo tipagem.
     */
    private PaymentProviderResponse toResponse(PaymentProvider provider) {
        PaymentConfig masked = paymentService.maskConfig(provider.getConfig());
        
        PaymentConfigResponse configDto = null;
        if (masked != null) {
            configDto = new PaymentConfigResponse(
                masked.publicKey(),
                masked.accessToken(),
                masked.webhookSecret(),
                masked.sandbox()
            );
        }
 
        InstallmentConfigResponse instDto = null;
        if (provider.getInstallments() != null) {
            instDto = new InstallmentConfigResponse(
                provider.getInstallments().enabled(),
                provider.getInstallments().maxInstallments(),
                provider.getInstallments().freeInstallments(),
                provider.getInstallments().minInstallmentAmount(),
                provider.getInstallments().interestRate()
            );
        }
 
        return PaymentProviderResponse.builder()
                .id(provider.getId())
                .name(provider.getName())
                .enabled(provider.isEnabled())
                .installments(instDto)
                .config(configDto)
                .createdAt(provider.getCreatedAt())
                .updatedAt(provider.getUpdatedAt())
                .build();
    }
}
