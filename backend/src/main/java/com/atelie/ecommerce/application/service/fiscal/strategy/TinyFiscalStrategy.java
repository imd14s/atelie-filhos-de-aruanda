package com.atelie.ecommerce.application.service.fiscal.strategy;


import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
@Component
@ConditionalOnProperty(name = "fiscal.provider", havingValue = "tiny", matchIfMissing = false)
public class TinyFiscalStrategy extends AbstractFiscalStrategy {

    public TinyFiscalStrategy(RestTemplate restTemplate) {
        super(restTemplate);
    }

    @Override
    public String getProviderName() {
        return "Tiny";
    }

    @Override
    public String emitInvoice(UUID orderId) {
        throw new UnsupportedOperationException("Tiny Fiscal integration not implemented yet. Set fiscal.provider to another provider or implement this integration.");
    }

    @Override
    public String getInvoicePdfUrl(String externalReference) {
        throw new UnsupportedOperationException("Tiny Fiscal PDF retrieval not implemented yet.");
    }
}
