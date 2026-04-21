package com.atelie.ecommerce.application.dto.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;



/**
 * DTO genérico para retornos de status de operações administrativas (Cache, Limpeza, etc).
 * Substitui Mapas genéricos para garantir tipagem forte e CamelCase.
 */
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CacheStatusResponse {
    private boolean success;
    private String message;
}
