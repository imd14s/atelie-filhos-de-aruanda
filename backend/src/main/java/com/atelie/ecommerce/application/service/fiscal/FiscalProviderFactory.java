package com.atelie.ecommerce.application.service.fiscal;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.application.service.fiscal.strategy.AbstractFiscalStrategy;
import com.atelie.ecommerce.application.service.fiscal.strategy.BlingFiscalStrategy;
import com.atelie.ecommerce.application.service.fiscal.strategy.ENotasFiscalStrategy;
import com.atelie.ecommerce.application.service.fiscal.strategy.TinyFiscalStrategy;
import com.atelie.ecommerce.domain.fiscal.model.FiscalProvider;
import com.atelie.ecommerce.infrastructure.persistence.fiscal.JpaFiscalIntegrationRepository;

@Service
public class FiscalProviderFactory {

    private final JpaFiscalIntegrationRepository repository;
    private final DynamicConfigService configService;
    private final Map<String, AbstractFiscalStrategy> strategies = new HashMap<>();

    public FiscalProviderFactory(JpaFiscalIntegrationRepository repository, RestTemplate restTemplate, DynamicConfigService configService) {
        this.repository = repository;
        this.configService = configService;

        // Registrar as estratégias disponíveis
        strategies.put("bling", new BlingFiscalStrategy(restTemplate));
        strategies.put("tiny", new TinyFiscalStrategy(restTemplate));
        strategies.put("enotas", new ENotasFiscalStrategy(restTemplate));
    }

    public Optional<FiscalProvider> getActiveProvider() {
        return repository.findByActiveTrue()
                .map(entity -> {
                    AbstractFiscalStrategy strategy = strategies.get(entity.getProviderName().toLowerCase());
                    if (strategy != null) {
                        String apiKey = configService.getString("app.fiscal." + entity.getProviderName().toLowerCase() + ".api-key");
                        strategy.setCredentials(apiKey, entity.getApiUrl());
                    }
                    return strategy;
                });
    }
}
