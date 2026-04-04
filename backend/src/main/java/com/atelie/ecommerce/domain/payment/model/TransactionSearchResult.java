package com.atelie.ecommerce.domain.payment.model;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * Representa o resultado de uma busca paginada de transações no gateway.
 * Alinhado com a Onda 5 da Mega Operação de Profissionalização na Fase 12-B.
 */
@Getter
@Builder
public class TransactionSearchResult {
    private final List<TransactionSummary> transactions;
    private final long total;
    private final int offset;
    private final int limit;

    public boolean isEmpty() {
        return transactions == null || transactions.isEmpty();
    }
}
