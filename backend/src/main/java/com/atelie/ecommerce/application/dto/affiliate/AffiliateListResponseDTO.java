package com.atelie.ecommerce.application.dto.affiliate;

import java.util.List;



/**
 * DTO para listagem de affiliates.
 * Utilizado para retornar lista paginada de affiliates.
 */
public record AffiliateListResponseDTO(
    List<AffiliateDTO> affiliates,
    Integer total,
    Integer page,
    Integer size
) {}
