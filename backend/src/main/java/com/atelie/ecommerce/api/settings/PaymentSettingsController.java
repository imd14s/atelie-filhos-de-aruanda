package com.atelie.ecommerce.api.settings;

import com.atelie.ecommerce.api.settings.dto.PaymentProviderResponse;
import com.atelie.ecommerce.application.service.settings.PaymentSettingsService;
import com.atelie.ecommerce.domain.payment.model.PaymentProvider;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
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
     * @return Lista de provedores com campos sensíveis mascarados.
     */
    @GetMapping
    public ResponseEntity<List<PaymentProviderResponse>> getAll() {
        List<PaymentProviderResponse> responses = paymentService.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    /**
     * Atualiza um provedor de pagamento.
     * @param id ID do provedor.
     * @param payload Dados atualizados do provedor.
     * @return Provedor atualizado ou 404 se não encontrado.
     */
    @PutMapping("/{id}")
    public ResponseEntity<PaymentProviderResponse> update(@PathVariable UUID id, @RequestBody PaymentProvider payload) {
        return paymentService.update(id, payload)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Alterna o estado de ativação de um provedor de pagamento (toggle).
     * @param id ID do provedor.
     * @param payload Map contendo a chave 'enabled' com o novo estado.
     * @return Provedor atualizado ou 404 se não encontrado.
     */
    @PatchMapping("/{id}/toggle")
    public ResponseEntity<PaymentProviderResponse> toggle(@PathVariable UUID id, @RequestBody Map<String, Boolean> payload) {
        if (!payload.containsKey("enabled")) {
            return ResponseEntity.badRequest().build();
        }
        return paymentService.toggle(id, payload.get("enabled"))
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Converte o PaymentProvider para Map mascarando campos sensíveis no config.
     */
    private PaymentProviderResponse toResponse(PaymentProvider provider) {
        return PaymentProviderResponse.builder()
                .id(provider.getId())
                .name(provider.getName())
                .enabled(provider.isEnabled())
                .installments(provider.getInstallments())
                .createdAt(provider.getCreatedAt())
                .updatedAt(provider.getUpdatedAt())
                .config(paymentService.maskSensitiveFields(provider.getConfig()))
                .build();
    }
}
