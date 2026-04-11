package com.atelie.ecommerce.application.service.creator;

import com.atelie.ecommerce.domain.creator.model.Creator;

import java.util.UUID;

/**
 * Interface para o serviço de Creator.
 * Define os contratos para operações de criadores.
 */
public interface CreatorService {
    Creator findById(UUID id);
    Creator findByUserId(UUID userId);
    Creator create(Creator creator);
    Creator approve(UUID id, String rejectionReason);
    Creator reject(UUID id, String reason);
    Creator suspend(UUID id, String reason);
    Creator reinstate(UUID id);
}
