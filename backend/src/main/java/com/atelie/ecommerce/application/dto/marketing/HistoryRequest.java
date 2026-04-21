package com.atelie.ecommerce.application.dto.marketing;

import java.util.UUID;



/**
 * DTO para solicitação de registro de visualização de produto.
 */
public record HistoryRequest(UUID productId) {
}
