package com.atelie.ecommerce.domain.config.gateway;

import java.util.List;
import java.util.Optional;

import com.atelie.ecommerce.domain.config.model.AiConfig;

/**
 * Interface de gateway para acesso a configurações de IA.
 * Abstrai a persistência da camada de domínio.
 */
public interface AiConfigGateway {
    List<AiConfig> findAll();
    Optional<AiConfig> findByNomeIa(String nomeIa);
    AiConfig save(AiConfig config);
}
