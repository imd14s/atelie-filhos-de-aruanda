package com.atelie.ecommerce.application.service.fiscal;

import com.atelie.ecommerce.domain.fiscal.FiscalIntegration;
import com.atelie.ecommerce.domain.fiscal.FiscalIntegrationGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Serviço de aplicação para gestão de integrações fiscais.
 * Centraliza a lógica de negócio e as regras de persistência.
 */
@Service
@RequiredArgsConstructor
public class FiscalIntegrationService {

    private final FiscalIntegrationGateway fiscalGateway;

    /**
     * Lista todas as integrações com paginação.
     */
    @Transactional(readOnly = true)
    public Page<FiscalIntegration> findAll(Pageable pageable) {
        return fiscalGateway.findAll(pageable);
    }

    /**
     * Salva ou atualiza uma integração.
     */
    @Transactional
    public FiscalIntegration save(FiscalIntegration integration) {
        return fiscalGateway.save(integration);
    }

    /**
     * Verifica se existe por ID.
     */
    @Transactional(readOnly = true)
    public boolean existsById(UUID id) {
        return fiscalGateway.existsById(id);
    }

    /**
     * Deleta uma integração por ID.
     */
    @Transactional
    public void deleteById(UUID id) {
        fiscalGateway.deleteById(id);
    }
}
