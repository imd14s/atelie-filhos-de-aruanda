package com.atelie.ecommerce.application.service.fiscal;


import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.domain.fiscal.FiscalIntegration;
import com.atelie.ecommerce.domain.fiscal.FiscalIntegrationGateway;
import lombok.RequiredArgsConstructor;
/**
 * Serviço de aplicação para gestão de integrações fiscais.
 * Centraliza a lógica de negócio e as regras de persistência.
 */
@Service
@RequiredArgsConstructor
public class FiscalIntegrationService {

    private final FiscalIntegrationGateway fiscalGateway;
    private final AuditService auditService;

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
    public FiscalIntegration saveIntegration(FiscalIntegration integration, UserPrincipal principal) {
        FiscalIntegration saved = fiscalGateway.save(integration);
        
        auditService.log(
            AuditAction.UPDATE,
            AuditResource.CONFIG,
            saved.id().toString(),
            "Integração fiscal salva/atualizada: " + saved.providerName(),
            principal
        );
        
        return saved;
    }

    /**
     * Verifica se existe por ID.
     */
    @Transactional(readOnly = true)
    public boolean existsById(UUID integrationId) {
        return fiscalGateway.existsById(integrationId);
    }

    /**
     * Deleta uma integração por ID.
     */
    @Transactional
    public void deleteById(UUID integrationId, UserPrincipal principal) {
        fiscalGateway.deleteById(integrationId);
        
        auditService.log(
            AuditAction.DELETE,
            AuditResource.CONFIG,
            integrationId.toString(),
            "Integração fiscal removida.",
            principal
        );
    }
}
