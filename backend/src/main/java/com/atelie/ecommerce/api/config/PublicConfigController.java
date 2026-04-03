package com.atelie.ecommerce.api.config;

import com.atelie.ecommerce.api.config.dto.AnalyticsConfigResponse;
import com.atelie.ecommerce.api.config.dto.MercadoPagoConfigResponse;
import com.atelie.ecommerce.application.service.config.PublicConfigService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/**
 * Controller providing public configuration settings for the front-end application.
 * Follows Clean Architecture by delegating processing and retrieval logic to services.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/config/public")
public class PublicConfigController {

    private final PublicConfigService publicConfigService;
    private final PaymentService paymentService;

    /**
     * Retrieves the public key and basic configuration for Mercado Pago integration.
     * 
     * @return ResponseEntity with MercadoPagoConfigResponse data.
     */
    @GetMapping("/mercado-pago/public-key")
    public ResponseEntity<MercadoPagoConfigResponse> getMercadoPagoPublicKey() {
        log.debug("Fetching public Mercado Pago configuration");
        return ResponseEntity.ok(publicConfigService.getMercadoPagoPublicKey());
    }

    /**
     * Provides dynamic installment options based on the transaction amount and card BIN.
     * 
     * @param amount Transaction value.
     * @param bin First six digits of the card (BIN).
     * @param paymentMethodId Selected payment method ID.
     * @return Installment options or error details.
     */
    @GetMapping("/mercado-pago/installments")
    public ResponseEntity<Object> getInstallments(
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) String bin,
            @RequestParam(required = false) String paymentMethodId
    ) {
        log.debug("Fetching dynamic installments for amount: {} (BIN: {}, PM: {})", amount, bin, paymentMethodId);
        TransactionResult result = paymentService.getInstallments(amount, bin, paymentMethodId);
        if (!result.isError()) {
            return ResponseEntity.ok(result.getRawPayload().get("installments"));
        }
        return ResponseEntity.badRequest().body(result.getRawPayload());
    }

    /**
     * Retrieves GA4 and Google Ads tracking IDs for front-end analytics.
     * 
     * @return ResponseEntity with AnalyticsConfigResponse tracking IDs.
     */
    @GetMapping("/analytics")
    public ResponseEntity<AnalyticsConfigResponse> getAnalyticsConfig() {
        log.debug("Fetching public analytics trackings");
        return ResponseEntity.ok(publicConfigService.getAnalyticsConfig());
    }
}
