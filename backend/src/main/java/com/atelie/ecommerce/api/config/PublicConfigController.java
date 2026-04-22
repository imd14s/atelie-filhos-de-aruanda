package com.atelie.ecommerce.api.config;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.atelie.ecommerce.application.dto.config.InstallmentsResponse;
import com.atelie.ecommerce.application.service.config.dto.AnalyticsConfigResponse;
import com.atelie.ecommerce.application.service.config.dto.MercadoPagoConfigResponse;
import com.atelie.ecommerce.application.service.config.PublicConfigService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;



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
     * Aligned with Phase 3 Audit: Strictly typed response.
     * 
     * @param amount Transaction value.
     * @param bin First six digits of the card (BIN).
     * @param paymentMethodId Selected payment method ID.
     * @return Installment options or error details.
     */
    @GetMapping("/mercado-pago/installments")
    public ResponseEntity<InstallmentsResponse> getInstallments(
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) String bin,
            @RequestParam(required = false) String paymentMethodId
    ) {
        log.debug("Fetching dynamic installments for amount: {} (BIN: {}, PM: {})", amount, bin, paymentMethodId);
        TransactionResult result = paymentService.getInstallments(amount, bin, paymentMethodId);
        
        if (result.isError() || result.getRawPayload() == null || !result.getRawPayload().containsKey("installments")) {
            return ResponseEntity.badRequest().build();
        }

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> installmentsList = (List<Map<String, Object>>) result.getRawPayload().get("installments");
        
        if (installmentsList == null) {
            return ResponseEntity.ok(new InstallmentsResponse(Collections.emptyList()));
        }

        List<InstallmentsResponse.InstallmentOption> options = installmentsList.stream()
                .map(this::mapToInstallmentOption)
                .collect(Collectors.toList());

        return ResponseEntity.ok(new InstallmentsResponse(options));
    }

    private InstallmentsResponse.InstallmentOption mapToInstallmentOption(Map<String, Object> map) {
        @SuppressWarnings("unchecked")
        Map<String, Object> issuerMap = (Map<String, Object>) map.get("issuer");
        InstallmentsResponse.Issuer issuer = null;
        if (issuerMap != null) {
            issuer = new InstallmentsResponse.Issuer(
                String.valueOf(issuerMap.get("id")),
                (String) issuerMap.get("name")
            );
        }

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> payerCostsList = (List<Map<String, Object>>) map.get("payer_costs");
        List<InstallmentsResponse.PayerCost> payerCosts = Collections.emptyList();
        
        if (payerCostsList != null) {
            payerCosts = payerCostsList.stream()
                .map(pc -> new InstallmentsResponse.PayerCost(
                    (Integer) pc.get("installments"),
                    mapToBigDecimal(pc.get("installment_rate")),
                    mapToBigDecimal(pc.get("discount_rate")),
                    mapToBigDecimal(pc.get("installment_amount")),
                    mapToBigDecimal(pc.get("total_amount")),
                    (String) pc.get("recommended_message")
                ))
                .collect(Collectors.toList());
        }

        return new InstallmentsResponse.InstallmentOption(
            (String) map.get("payment_method_id"),
            (String) map.get("payment_type_id"),
            issuer,
            payerCosts
        );
    }

    private BigDecimal mapToBigDecimal(Object val) {
        if (val == null) return BigDecimal.ZERO;
        if (val instanceof BigDecimal bd) return bd;
        if (val instanceof Double d) return BigDecimal.valueOf(d);
        if (val instanceof Integer index) return BigDecimal.valueOf(index);
        if (val instanceof String s) return new BigDecimal(s);
        return BigDecimal.ZERO;
    }

  /**
   * Retrieves GA4 and Google Ads tracking IDs for front-end analytics.
   *
   * @return ResponseEntity with AnalyticsConfigResponse tracking IDs.
   */
  @GetMapping("/analytics")
  public ResponseEntity<AnalyticsConfigResponse> getAnalyticsConfig() {
    log.debug("Fetching public analytics trackings");
    AnalyticsConfigResponse config = publicConfigService.getAnalyticsConfig();
    
    String etag = generateEtag(config);
    
    return ResponseEntity.ok()
        .header(HttpHeaders.CACHE_CONTROL, "public, max-age=300")
        .header(HttpHeaders.ETAG, etag)
        .body(config);
  }

  private String generateEtag(AnalyticsConfigResponse config) {
    try {
      String content = config.ga4Enabled() + ":" + config.ga4MeasurementId() + ":" +
                       config.adsEnabled() + ":" + config.adsConversionId();
      MessageDigest md = MessageDigest.getInstance("MD5");
      byte[] digest = md.digest(content.getBytes(StandardCharsets.UTF_8));
      return "\"" + Base64.getEncoder().encodeToString(digest).substring(0, 16) + "\"";
    } catch (Exception entity) {
      return "\"" + System.currentTimeMillis() + "\"";
    }
  }
}
