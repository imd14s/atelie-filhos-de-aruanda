package com.atelie.ecommerce.application.service.fiscal.strategy;


import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
@Component
@ConditionalOnProperty(name = "fiscal.provider", havingValue = "enotas", matchIfMissing = false)
public class ENotasFiscalStrategy extends AbstractFiscalStrategy {

    public ENotasFiscalStrategy(RestTemplate restTemplate) {
        super(restTemplate);
    }

    @Override
    public String getProviderName() {
        return "eNotas";
    }

    @Override
    public String emitInvoice(UUID orderId) {
        throw new UnsupportedOperationException("eNotas Fiscal integration not implemented yet. Set fiscal.provider to another provider or implement this integration.");
    }

    @Override
    public String getInvoicePdfUrl(String externalReference) {
        throw new UnsupportedOperationException("eNotas Fiscal PDF retrieval not implemented yet.");
    }
}
