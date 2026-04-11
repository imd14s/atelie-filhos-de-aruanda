package com.atelie.ecommerce.application.dto.creator;

import java.util.List;

/**
 * DTO para listagem de creators.
 * Utilizado para retornar lista paginada de creators.
 */
public record CreatorListResponseDTO(
    List<CreatorDTO> creators,
    Integer total,
    Integer page,
    Integer size
) {}
