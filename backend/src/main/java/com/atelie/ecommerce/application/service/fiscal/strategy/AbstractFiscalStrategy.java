package com.atelie.ecommerce.application.service.fiscal.strategy;

import org.springframework.web.client.RestTemplate;

import com.atelie.ecommerce.domain.fiscal.model.FiscalProvider;

public abstract class AbstractFiscalStrategy implements FiscalProvider {

    protected final RestTemplate restTemplate;
    protected String apiKey;
    protected String apiUrl;

    protected AbstractFiscalStrategy(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public void setCredentials(String apiKey, String apiUrl) {
        this.apiKey = apiKey;
        this.apiUrl = apiUrl;
    }
}
