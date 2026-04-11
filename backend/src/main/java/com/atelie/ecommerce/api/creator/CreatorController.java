package com.atelie.ecommerce.api.creator;

import com.atelie.ecommerce.application.dto.creator.*;
import com.atelie.ecommerce.application.service.creator.CreatorService;
import com.atelie.ecommerce.application.service.creator.CreatorCommissionService;
import com.atelie.ecommerce.application.service.creator.CreatorMetricsService;
import com.atelie.ecommerce.api.creator.mapper.CreatorMapper;
import com.atelie.ecommerce.api.creator.mapper.CreatorCommissionMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Controller para operações do Creator.
 * Responsável por fornecer dados e ações para o dashboard do creator.
 */
@RestController
@RequestMapping("/api/creator")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CREATOR')")
public class CreatorController {

    private final CreatorService creatorService;
    private final CreatorCommissionService commissionService;
    private final CreatorMetricsService metricsService;
    private final CreatorMapper creatorMapper;
    private final CreatorCommissionMapper commissionMapper;

    /**
     * Retorna métricas do dashboard do creator.
     * @return métricas consolidadas
     */
    @GetMapping("/dashboard")
    public ResponseEntity<CreatorMetricsDTO> getDashboard() {
        // TODO: Implementar busca de métricas do dashboard
        return ResponseEntity.ok().build();
    }

    /**
     * Retorna cupons do creator.
     * @return lista de cupons
     */
    @GetMapping("/coupon")
    public ResponseEntity<CreatorCouponDTO> getCoupon() {
        // TODO: Implementar busca de cupons
        return ResponseEntity.ok().build();
    }

    /**
     * Retorna comissões do creator.
     * @return lista de comissões
     */
    @GetMapping("/commissions")
    public ResponseEntity<List<CreatorCommissionDTO>> getCommissions() {
        // TODO: Implementar busca de comissões
        return ResponseEntity.ok(List.of());
    }

    /**
     * Retorna métricas detalhadas do creator.
     * @return métricas do creator
     */
    @GetMapping("/metrics")
    public ResponseEntity<CreatorMetricsDTO> getMetrics() {
        // TODO: Implementar busca de métricas
        return ResponseEntity.ok().build();
    }

    /**
     * Envia mensagem para o suporte.
     * @param request mensagem a ser enviada
     * @return mensagem criada
     */
    @PostMapping("/support/message")
    public ResponseEntity<CreatorSupportMessageDTO> sendMessage(
            @Valid @RequestBody CreatorSupportMessageRequest request) {
        // TODO: Implementar envio de mensagem
        return ResponseEntity.ok().build();
    }

    /**
     * Retorna histórico de mensagens do creator.
     * @return lista de mensagens
     */
    @GetMapping("/support/messages")
    public ResponseEntity<List<CreatorSupportMessageDTO>> getMessages() {
        // TODO: Implementar busca de mensagens
        return ResponseEntity.ok(List.of());
    }
}
