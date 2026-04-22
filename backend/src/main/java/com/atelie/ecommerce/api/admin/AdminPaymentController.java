package com.atelie.ecommerce.api.admin;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.domain.payment.model.TransactionSearchResult;

/**
 * Controller administrativo para gestão de pagamentos entity fluxo de caixa.
 * Expõe funcionalidades de auditoria financeira para o Dashboard Admin.
 * Alinhado com a Onda 5 da Mega Operação de Profissionalização na Fase 12-B.
 */
@RestController
@RequestMapping("/api/admin/payments")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Validated
public class AdminPaymentController {

    private final PaymentService paymentService;

    /**
     * Lista todas as transações do gateway de forma paginada.
     * Padrão profissional de 20 itens por página.
     */
    @GetMapping
    public ResponseEntity<TransactionSearchResult> listTransactions(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        
        return ResponseEntity.ok(paymentService.listTransactions(page, size));
    }
}
