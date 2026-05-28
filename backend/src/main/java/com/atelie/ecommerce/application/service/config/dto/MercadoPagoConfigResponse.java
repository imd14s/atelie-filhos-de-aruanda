package com.atelie.ecommerce.application.service.config.dto;

/**
 * Public Mercado Pago configuration exposed to the storefront.
 *
 * <p>Hybrid contract aligned with v0.2:
 * <ul>
 *   <li><b>publicKey</b> comes from {@code .env} (sensitive credential).</li>
 *   <li>The remaining flags ({@code pixActive}, {@code cardActive}, {@code pixDiscountPercent},
 *       {@code maxInstallments}, {@code interestFree}) come from
 *       {@code service_provider_configs.config_json} so the admin Dashboard controls them.</li>
 * </ul>
 *
 * @param disabled            true when the Mercado Pago integration is disabled
 *                            (provider missing, config missing or publicKey not configured).
 * @param publicKey           Mercado Pago public key for the active mode.
 * @param pixActive           whether the PIX payment method is enabled.
 * @param pixDiscountPercent  percentage discount applied when paying via PIX.
 * @param cardActive          whether the card payment method is enabled.
 * @param maxInstallments     maximum installments offered for credit card.
 * @param interestFree        number of installments offered without interest.
 */
public record MercadoPagoConfigResponse(boolean disabled, String publicKey, boolean pixActive,
		double pixDiscountPercent, boolean cardActive, int maxInstallments, int interestFree) {

	/**
	 * Builds a response signalling the integration is off (no public key, no active method).
	 *
	 * @return a response with {@code disabled=true} and every flag/value zeroed.
	 */
	public static MercadoPagoConfigResponse asDisabled() {
		return new MercadoPagoConfigResponse(true, null, false, 0.0, false, 0, 0);
	}
}
