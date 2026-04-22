package com.atelie.ecommerce.domain.payment.model;


import java.math.BigDecimal;
import java.time.OffsetDateTime;
/**
 * Resumo de uma transação para exibição em listagens.
 * Substitui o Map<String, Object> genérico em TransactionSearchResult.
 */
public record TransactionSummary(
    String externalId,
    String externalReference,
    String status,
    String statusDetail,
    String paymentMethodId,
    BigDecimal amount,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {}
