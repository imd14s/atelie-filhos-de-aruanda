package com.atelie.ecommerce.api.marketing.dto;

import java.util.UUID;

/**
 * DTO para solicitação de registro de visualização de produto.
 */
public record HistoryRequest(UUID productId) {
}
