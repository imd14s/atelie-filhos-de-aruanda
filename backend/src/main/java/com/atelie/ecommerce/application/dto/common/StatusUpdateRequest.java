package com.atelie.ecommerce.application.dto.common;

import jakarta.validation.constraints.NotNull;

/**
 * DTO genérico para atualização de status (ativo/inativo,
 * habilitado/desabilitado). Usado para evitar o envio de booleanos brutos no
 * corpo da requisição.
 *
 * @param status
 *            O novo valor booleano para o estado do recurso.
 */
public record StatusUpdateRequest(@NotNull(message = "O campo status é obrigatório") Boolean status) {
}
