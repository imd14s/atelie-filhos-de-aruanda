package com.atelie.ecommerce.application.service.shipping;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.atelie.ecommerce.domain.exception.ShippingException;
import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;
@Service
public class MelhorEnvioAuthService {

    private static final Logger log = LoggerFactory.getLogger(MelhorEnvioAuthService.class);

    private final MelhorEnvioClient client;

    @Value("${app.melhorenvio.api-key:}")
    private String apiKey;

    @Value("${app.melhorenvio.mode:sandbox}")
    private String mode;

    public MelhorEnvioAuthService(MelhorEnvioClient client) {
        this.client = client;
    }

    public String getValidToken(String providerName) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new ShippingException("Falha na Cotação: O 'Token' do Melhor Envio não foi configurado. Defina app.melhorenvio.api-key.");
        }

        log.info("[MELHOR-ENVIO] Usando token para modo: {}", mode);
        return apiKey;
    }

    public String getBaseUrl(String providerName) {
        return "sandbox".equalsIgnoreCase(mode)
                ? "https://sandbox.melhorenvio.com.br"
                : "https://www.melhorenvio.com.br";
    }
}