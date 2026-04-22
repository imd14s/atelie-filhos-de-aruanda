package com.atelie.ecommerce.application.service.fiscal.strategy;


import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
@Component
@ConditionalOnProperty(name = "fiscal.provider", havingValue = "bling", matchIfMissing = false)
public class BlingFiscalStrategy extends AbstractFiscalStrategy {

    public BlingFiscalStrategy(RestTemplate restTemplate) {
        super(restTemplate);
    }

    @Override
    public String getProviderName() {
        return "Bling";
    }

    @Override
    public String emitInvoice(UUID orderId) {
        throw new UnsupportedOperationException("Bling Fiscal integration not implemented yet. Set fiscal.provider to another provider or implement this integration.");
    }

    @Override
    public String getInvoicePdfUrl(String externalReference) {
        throw new UnsupportedOperationException("Bling Fiscal PDF retrieval not implemented yet.");
    }
}
