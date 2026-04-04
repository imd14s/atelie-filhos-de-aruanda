package com.atelie.ecommerce.api.settings;

import com.atelie.ecommerce.api.settings.dto.PaymentProviderResponse;
import com.atelie.ecommerce.api.settings.dto.ToggleStatusRequest;
import com.atelie.ecommerce.application.service.settings.PaymentSettingsService;
import com.atelie.ecommerce.domain.payment.model.PaymentProvider;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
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
    public ResponseEntity<PaymentProviderResponse> toggle(@PathVariable UUID id, @Valid @RequestBody ToggleStatusRequest payload) {
        return paymentService.toggle(id, payload.enabled())
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Converte o PaymentProvider para DTO mascarando campos sensíveis e garantindo tipagem.
     */
    private PaymentProviderResponse toResponse(PaymentProvider provider) {
        Map<String, Object> maskedConfig = paymentService.maskSensitiveFields(provider.getConfig());
        
        com.atelie.ecommerce.api.settings.dto.PaymentConfigResponse configDto = 
            new com.atelie.ecommerce.api.settings.dto.PaymentConfigResponse(
                (String) maskedConfig.get("publicKey"),
                (String) maskedConfig.get("accessToken"),
                (String) maskedConfig.get("webhookSecret"),
                maskedConfig.get("sandbox") != null && (Boolean) maskedConfig.get("sandbox")
            );

        Map<String, Object> inst = provider.getInstallments();
        boolean instEnabled = inst != null && Boolean.TRUE.equals(inst.get("enabled"));
        Integer maxInst = inst != null ? (Integer) inst.get("maxInstallments") : 0;
        Integer freeInst = inst != null ? (Integer) inst.get("freeInstallments") : 0;
        
        BigDecimal minAmount = BigDecimal.ZERO;
        BigDecimal interest = BigDecimal.ZERO;
        
        if (inst != null) {
            minAmount = mapToBigDecimal(inst.get("minInstallmentAmount"));
            interest = mapToBigDecimal(inst.get("interestRate"));
        }

        com.atelie.ecommerce.api.settings.dto.InstallmentConfigResponse instDto = 
            new com.atelie.ecommerce.api.settings.dto.InstallmentConfigResponse(
                instEnabled,
                maxInst,
                freeInst,
                minAmount,
                interest
            );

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

    private BigDecimal mapToBigDecimal(Object val) {
        if (val == null) return BigDecimal.ZERO;
        if (val instanceof BigDecimal bd) return bd;
        if (val instanceof Double d) return BigDecimal.valueOf(d);
        if (val instanceof Integer i) return BigDecimal.valueOf(i);
        if (val instanceof String s) return new BigDecimal(s);
        return BigDecimal.ZERO;
    }
}
