package com.atelie.ecommerce.application.service.config;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.application.service.config.dto.AnalyticsConfigResponse;
import com.atelie.ecommerce.application.service.config.dto.MercadoPagoConfigResponse;
import com.atelie.ecommerce.domain.config.SystemConfig;
import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class PublicConfigService {

	private static final Logger log = LoggerFactory.getLogger(PublicConfigService.class);
	private static final String PROVIDER_CODE = "MERCADO_PAGO";
	private static final String CONFIG_ENVIRONMENT = "PRODUCTION";

	private final SystemConfigService systemConfigService;
	private final ServiceProviderConfigGateway providerConfigGateway;
	private final ObjectMapper objectMapper;

	@Value("${app.mercadopago.mode}")
	private String mode;

	@Value("${app.mercadopago.sandbox.public-key:}")
	private String sandboxPublicKey;

	@Value("${app.mercadopago.production.public-key:}")
	private String productionPublicKey;

	public PublicConfigService(SystemConfigService systemConfigService,
			ServiceProviderConfigGateway providerConfigGateway, ObjectMapper objectMapper) {
		this.systemConfigService = systemConfigService;
		this.providerConfigGateway = providerConfigGateway;
		this.objectMapper = objectMapper;
	}

	public AnalyticsConfigResponse getAnalyticsConfig() {
		List<SystemConfig> allConfigs = systemConfigService.getAllCurrentSystemConfigsAsList();

		boolean ga4Enabled = allConfigs.stream().filter(config -> "GA4_ENABLED".equals(config.configKey()))
				.map(config -> Boolean.parseBoolean(config.value())).findFirst().orElse(false);

		String ga4MeasurementId = allConfigs.stream().filter(config -> "GA4_MEASUREMENT_ID".equals(config.configKey()))
				.map(SystemConfig::value).findFirst().orElse(null);

		boolean adsEnabled = allConfigs.stream().filter(config -> "ADS_ENABLED".equals(config.configKey()))
				.map(config -> Boolean.parseBoolean(config.value())).findFirst().orElse(false);

		String adsConversionId = allConfigs.stream().filter(config -> "ADS_CONVERSION_ID".equals(config.configKey()))
				.map(SystemConfig::value).findFirst().orElse(null);

		return new AnalyticsConfigResponse(ga4Enabled, ga4MeasurementId, adsEnabled, adsConversionId);
	}

	/**
	 * Builds the public Mercado Pago configuration consumed by the storefront.
	 *
	 * <p>Contract:
	 * <ul>
	 *   <li><b>mode</b> and <b>publicKey</b> come exclusively from the {@code .env}
	 *       via {@code app.mercadopago.*} properties (credentials and environment
	 *       selection are environment-controlled, not Dashboard-controlled).</li>
	 *   <li><b>Method flags</b> (PIX/card active, discounts, max installments) still
	 *       come from {@code service_provider_configs.config_json} so the admin
	 *       Dashboard can toggle behavior without redeploying.</li>
	 * </ul>
	 *
	 * <p>Returns a disabled response when the provider config row is missing, the
	 * JSON is malformed, or the public key for the active mode is not configured.
	 *
	 * @return the public Mercado Pago configuration projection.
	 */
	public MercadoPagoConfigResponse getMercadoPagoPublicKey() {
		String resolvedMode = mode == null ? "" : mode.toLowerCase();
		String publicKey = "sandbox".equals(resolvedMode) ? sandboxPublicKey : productionPublicKey;

		if (publicKey == null || publicKey.isBlank()) {
			log.warn("[MP-PUBLIC] publicKey ausente no .env para mode={}. Retornando disabled.", resolvedMode);
			return MercadoPagoConfigResponse.asDisabled();
		}

		Optional<String> configJson = providerConfigGateway.findConfigJson(PROVIDER_CODE, CONFIG_ENVIRONMENT);

		if (configJson.isEmpty()) {
			log.warn("[MP-PUBLIC] Configuração ausente para {}", PROVIDER_CODE);
			return MercadoPagoConfigResponse.asDisabled();
		}

		JsonNode root;
		try {
			root = objectMapper.readTree(configJson.get());
		} catch (Exception parseException) {
			log.warn("[MP-PUBLIC] JSON inválido em service_provider_configs: {}", parseException.getMessage());
			return MercadoPagoConfigResponse.asDisabled();
		}

		JsonNode methodsNode = root.path("methods").path("enabled");
		JsonNode pixNode = methodsNode.path("pix");
		JsonNode cardNode = methodsNode.path("card");

		boolean pixActive = pixNode.path("active").asBoolean(false);
		double pixDiscountPercent = pixNode.path("discountPercent").asDouble(0.0);
		boolean cardActive = cardNode.path("active").asBoolean(false);
		int maxInstallments = cardNode.path("maxInstallments").asInt(0);
		int interestFree = cardNode.path("interestFree").asInt(0);

		return new MercadoPagoConfigResponse(false, publicKey, pixActive, pixDiscountPercent, cardActive,
				maxInstallments, interestFree);
	}
}
