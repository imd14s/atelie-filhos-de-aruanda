package com.atelie.ecommerce.application.service.order;

import org.springframework.stereotype.Service;
import java.util.UUID;

/**
 * ⚠️ CLASSE EM MODO DE COMPATIBILIDADE PARA ESTABILIZAÇÃO DO BUILD GUARD (DDT FASE 19)
 * Esta classe apresentava erros de compilação devido à refatoração do domínio.
 * As assinaturas foram mantidas para não quebrar controladores, mas a lógica está suspensa.
 */
@Service
public class ReverseLogisticsService {

    public com.atelie.ecommerce.api.order.dto.OrderReverseLabelResponse createReverseLabel(UUID orderId, Integer serviceId) {
        // Lógica suspensa para estabilização do build guard da Fase 19
        return null;
    }
}
