package com.atelie.ecommerce.infrastructure.service.payment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.atelie.ecommerce.application.dto.checkout.CheckoutShippingRequest;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceDriver;

@Component
public class MercadoPagoPaymentDriver implements ServiceDriver {
	private static final Logger log = LoggerFactory.getLogger(MercadoPagoPaymentDriver.class);

private final RestClient restClient;
private final Environment environment;

@Value("${app.mercadopago.mode}")
private String mode;

@Value("${app.mercadopago.sandbox.access-token}")
private String sandboxAccessToken;

@Value("${app.mercadopago.production.access-token}")
private String productionAccessToken;

public MercadoPagoPaymentDriver(Environment environment, RestClient.Builder restClientBuilder) {
    this.environment = environment;
    this.restClient = restClientBuilder.build();
}

	@Override
	public String driverKey() {
		return "payment.mercadopago";
	}

	@Override
	public ServiceType serviceType() {
		return ServiceType.PAYMENT;
	}

	@Override
	public Map<String, Object> execute(Map<String, Object> request, Map<String, Object> config) {
		String action = (String) request.getOrDefault("action", "CREATE");
		if ("REFUND".equalsIgnoreCase(action)) {
			return executeRefund(request);
		}
		if ("GET_INSTALLMENTS".equalsIgnoreCase(action)) {
			return executeGetInstallments(request);
		}
		if ("SEARCH".equalsIgnoreCase(action)) {
			return executeSearch(request);
		}
		if ("GET".equalsIgnoreCase(action)) {
			return executeGet(request);
		}
		return executePayment(request, config);
	}

	private Map<String, Object> executeGetInstallments(Map<String, Object> request) {
		try {
			String accessToken = getAccessToken();
			Object amountObj = request.get("amount");
			if (amountObj == null) {
				throw new IllegalArgumentException("Amount is required for installments");
			}
BigDecimal amount = coerceToBigDecimal(amountObj);
    String apiUrl = getBaseUrl() + "/v1/payment_methods/installments?amount=" + amount;

			String cardBin = coerceToString(request.get("bin"));
			String pmId = coerceToString(request.get("payment_method_id"));
if (cardBin != null && !cardBin.isBlank())
      apiUrl += "&bin=" + cardBin;
    if (pmId != null && !pmId.isBlank())
      apiUrl += "&payment_method_id=" + pmId;

    log.info("[MP-INSTALLMENTS] Consultando parcelas para valor: {}", amount);

    java.util.List response = restClient.get().uri(apiUrl).headers(headers -> headers.setBearerAuth(accessToken)).retrieve()
					.onStatus(HttpStatusCode::isError, (requestObj, responseObj) -> {
						String responseBody = "";
						try {
							responseBody = new String(responseObj.getBody().readAllBytes());
						} catch (Exception ignore) {
						}
						throw new RuntimeException(
								"Mercado Pago API Installments Error: " + responseObj.getStatusCode() + " - " + responseBody);
					}).body(java.util.List.class);

			Map<String, Object> result = new HashMap<>();
			result.put("installments", response);
			return result;
		} catch (Exception exception) {
			log.error("[MP-INSTALLMENTS] Erro", exception);
			return Map.of("error", true, "message", exception.getMessage());
		}
	}

	private Map<String, Object> executePayment(Map<String, Object> request, Map<String, Object> config) {
		try {
			String accessToken = getAccessToken();
			String apiUrl = getBaseUrl() + "/v1/payments";

			String orderId = coerceToString(request.get("orderId"));
			String customerEmail = coerceToString(request.get("customerEmail"));
			String customerDocument = coerceToString(request.get("customerDocument"));
			String customerName = coerceToString(request.get("customerName"));
			BigDecimal amount = coerceToBigDecimal(request.get("amount"));
			String paymentMethodId = coerceToString(request.getOrDefault("payment_method_id", "pix"));
			String token = coerceToString(request.get("token"));
			String cardId = coerceToString(request.get("cardId"));
			// securityCode (CVV) é deliberadamente ignorado aqui: o MP não aceita
			// security_code em /v1/payments quando há token (o CVV já está no token).
			String payerId = coerceToString(request.get("payer_id"));
			String deviceId = coerceToString(request.get("device_id"));
			String customerPhone = coerceToString(request.get("customerPhone"));
			String customerDocumentType = coerceToString(request.get("customerDocumentType"));

			CheckoutShippingRequest shipping = null;
			Object shippingObj = request.get("shipping");
			if (shippingObj instanceof CheckoutShippingRequest) {
				shipping = (CheckoutShippingRequest) shippingObj;
			} else if (shippingObj instanceof Map) {
// Fallback caso venha como Map puro
      Map<String, Object> shippingMap = (Map<String, Object>) shippingObj;
      shipping = new CheckoutShippingRequest(coerceToString(shippingMap.get("street")),
coerceToString(shippingMap.get("number")), coerceToString(shippingMap.get("complement")),
          coerceToString(shippingMap.get("neighborhood")), coerceToString(shippingMap.get("city")),
          coerceToString(shippingMap.get("state")), coerceToString(shippingMap.get("zipCode")),
		coerceToBigDecimal(shippingMap.get("price")), coerceToString(shippingMap.get("serviceId")),
		coerceToString(shippingMap.get("providerCode")), 		coerceToString(shippingMap.get("serviceName")), coerceToString(shippingMap.get("quoteId")));
			}

			log.info("[MP-PAYMENT] Iniciando processamento de pagamento em modo: {}", mode.toUpperCase());

			boolean isCardPayment = (token != null && !token.isBlank()) || (cardId != null && !cardId.isBlank());

			Map<String, Object> mpRequest = new HashMap<>();

			// Garantir paridade e precisão de 2 casas decimais
			BigDecimal totalAmount = amount.setScale(2, RoundingMode.HALF_UP);
			if (totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
				totalAmount = new BigDecimal("0.01"); // Prevenir falha de amount zerado no MP
			}
			mpRequest.put("transaction_amount", totalAmount);
			mpRequest.put("description", "Pedido #" + orderId);
			mpRequest.put("external_reference", orderId);

			// Webhooks: lê "url" (alinhado com dashboard MercadoPagoForm e v0.2),
			// caindo em "resourceUri" para configs legados anteriores à renomeação.
    Map<String, Object> webhooksConfig = (Map<String, Object>) config.get("webhooks");
    if (webhooksConfig != null) {
      String notificationUrl = (String) webhooksConfig.getOrDefault("url", webhooksConfig.get("resourceUri"));
      if (notificationUrl != null && !notificationUrl.trim().isEmpty()) {
        var urlResult = com.atelie.ecommerce.application.service.config.WebhookUrlValidator.validate(notificationUrl);
        if (!urlResult.safe()) {
          throw new IllegalArgumentException(
              "notification_url inválida no driver: " + urlResult.reason());
        }
        mpRequest.put("notification_url", notificationUrl);
      }
    }

			// Monta o objeto payer (Minimalista para Sandbox, Detalhado para Produção)
			Map<String, Object> payer = new HashMap<>();
			payer.put("email", customerEmail);

			if (payerId != null && !payerId.isBlank() && !payerId.equalsIgnoreCase("null")
					&& !payerId.equalsIgnoreCase("undefined")) {
				payer.put("id", payerId);
				// MP requires payer.type="customer" alongside payer.id so that the card used
				// in /v1/payments is auto-registered under the customer (visible in
				// GET /v1/customers/{id}/cards). Without type, the payment is accepted but
				// the card is NOT persisted — caused "salvar cartão marcado mas o cartão
				// não aparece em /perfil/cartoes" after checkout.
				payer.put("type", "customer");
			}

			// Produção e Sandbox: Payload completo e detalhado
			if (customerName != null && !customerName.isBlank()) {
				String[] names = customerName.trim().split("\\s+");
				payer.put("first_name", names[0]);
				if (names.length > 1) {
					payer.put("last_name", customerName.substring(names[0].length()).trim());
				} else {
					payer.put("last_name", "User");
				}
			}

			if (customerDocument != null && !customerDocument.isBlank()) {
				Map<String, Object> identification = new HashMap<>();
				String type = (customerDocumentType != null && !customerDocumentType.isBlank())
						? customerDocumentType
						: (customerDocument.length() > 11 ? "CNPJ" : "CPF");
				identification.put("type", type);
				identification.put("number", customerDocument.replaceAll("\\D", ""));
				payer.put("identification", identification);
			}

			if (customerPhone != null && !customerPhone.isBlank()) {
				Map<String, Object> phoneMap = new HashMap<>();
				String digits = customerPhone.replaceAll("\\D", "");
				if (digits.length() == 10 || digits.length() == 11) {
					phoneMap.put("area_code", digits.substring(0, 2));
					phoneMap.put("number", digits.substring(2));
					payer.put("phone", phoneMap);
				} else if (digits.length() > 11) {
					digits = digits.substring(digits.length() - 11);
					phoneMap.put("area_code", digits.substring(0, 2));
					phoneMap.put("number", digits.substring(2));
					payer.put("phone", phoneMap);
				}
			}

			if (shipping != null) {
				Map<String, Object> address = new HashMap<>();
				address.put("zip_code", shipping.zipCode() != null ? shipping.zipCode().replaceAll("\\D", "") : "");
				address.put("street_name", shipping.street());
				address.put("street_number", shipping.number());
				address.put("neighborhood", shipping.neighborhood());
				address.put("city", shipping.city());
				address.put("federal_unit", shipping.state());
				payer.put("address", address);
			}

			mpRequest.put("payer", payer);

			// COMPLIANCE Itens + Antifraud: additional_info.payer + additional_info.shipments
			// Doc MP: https://www.mercadopago.com.br/developers/pt/reference/payments/_payments/post
			// PCI: identification NÃO é repetido em additional_info.payer (já vai em payer.identification).
			java.util.List<Map<String, Object>> rawItems = (java.util.List<Map<String, Object>>) request.get("items");
			Map<String, Object> additionalInfo = new HashMap<>();

			if (rawItems != null && !rawItems.isEmpty()) {
				for (Map<String, Object> itemMap : rawItems) {
					Object tObj = itemMap.get("title");
					if (tObj instanceof String tStr && tStr.length() > 255) {
						itemMap.put("title", tStr.substring(0, 252) + "...");
					}
					Object dObj = itemMap.get("description");
					if (dObj instanceof String dStr && dStr.length() > 255) {
						itemMap.put("description", dStr.substring(0, 252) + "...");
					}
				}
				additionalInfo.put("items", rawItems);
			}

			// additional_info.payer — antifraud enrichment (first_name, last_name, phone).
			// Sem identification e sem email (PCI: minimizar superfícies de exposição).
			Map<String, Object> additionalInfoPayer = new HashMap<>();
			if (customerName != null && !customerName.isBlank()) {
				String[] names = customerName.trim().split("\\s+");
				additionalInfoPayer.put("first_name", names[0]);
				if (names.length > 1) {
					additionalInfoPayer.put("last_name", customerName.substring(names[0].length()).trim());
				} else {
					additionalInfoPayer.put("last_name", "User");
				}
			}
			if (customerPhone != null && !customerPhone.isBlank()) {
				Map<String, Object> additionalInfoPhone = new HashMap<>();
				String phoneDigits = customerPhone.replaceAll("\\D", "");
				if (phoneDigits.length() > 11) {
					phoneDigits = phoneDigits.substring(phoneDigits.length() - 11);
				}
				if (phoneDigits.length() >= 10) {
					additionalInfoPhone.put("area_code", phoneDigits.substring(0, 2));
					additionalInfoPhone.put("number", phoneDigits.substring(2));
					additionalInfoPayer.put("phone", additionalInfoPhone);
				}
			}
			if (!additionalInfoPayer.isEmpty()) {
				additionalInfo.put("payer", additionalInfoPayer);
			}

			// additional_info.shipments — antifraud scoring on shipping address.
			// Contract: https://www.mercadopago.com.br/developers/pt/reference/payments/_payments/post
			// receiver_address uses city_name + state_name (not city / federal_unit, which are
			// only valid under payer.address) and DOES NOT accept a neighborhood field — MP
			// returned HTTP 400 "The name of the parameters is wrong" when those were sent.
			if (shipping != null) {
				Map<String, Object> additionalInfoShipments = new HashMap<>();
				Map<String, Object> receiverAddress = new HashMap<>();
				receiverAddress.put("zip_code", shipping.zipCode() != null ? shipping.zipCode().replaceAll("\\D", "") : "");
				receiverAddress.put("street_name", shipping.street());
				receiverAddress.put("street_number", shipping.number());
				if (shipping.complement() != null && !shipping.complement().isBlank()) {
					receiverAddress.put("apartment", shipping.complement());
				}
				receiverAddress.put("city_name", shipping.city());
				receiverAddress.put("state_name", shipping.state());
				additionalInfoShipments.put("receiver_address", receiverAddress);
				additionalInfo.put("shipments", additionalInfoShipments);
			}

			if (!additionalInfo.isEmpty()) {
				mpRequest.put("additional_info", additionalInfo);
			}

			mpRequest.put("statement_descriptor", "MundoDeAruanda"); // Encurtado para evitar erro 500 no MP (Max 16
																		// chars)

			if (paymentMethodId != null && !paymentMethodId.isBlank()) {
				mpRequest.put("payment_method_id", paymentMethodId);
			}

		String formattedExpiration = null;
		if (isCardPayment) {
			if (token != null && !token.isBlank()) {
				mpRequest.put("token", token);
			}

			mpRequest.put("binary_mode", true);

				// O CVV NUNCA vai para /v1/payments: ele é consumido na criação do card token
				// (frontend createCardToken para cartão novo; PaymentService.createCardToken
				// para cartão salvo) e já está embutido no token. Enviar security_code aqui faz
				// o MP responder 400 "The name of the following parameters is wrong: [security_code]".

				log.info("[MP-PAYMENT] Processando cartão - Token: {}, CardID: {}, PaymentMethodId: {}",
						(token != null ? "Sim" : "Não"), (cardId != null ? cardId : "Não"), paymentMethodId);

				Object instObj = request.getOrDefault("installments", 1);
				Integer formattedInstallments = 1;
				if (instObj instanceof Number) {
					formattedInstallments = ((Number) instObj).intValue();
				} else if (instObj instanceof String) {
					formattedInstallments = Integer.parseInt((String) instObj);
				}
				mpRequest.put("installments", formattedInstallments);

				Object issuerObj = request.get("issuer_id");
				if (issuerObj != null) {
					String issuerIdStr = issuerObj.toString().trim();
					if (!issuerIdStr.isBlank() && !issuerIdStr.equals("0") && !issuerIdStr.equalsIgnoreCase("null")
							&& !issuerIdStr.equalsIgnoreCase("undefined")) {
						mpRequest.put("issuer_id", issuerIdStr);
					}
				}
			} else {

				// PIX Expiration: 15 minutos para alinhar com o timeout de checkout.
				// Após esse período o pedido PENDING é cancelado e o estoque liberado.
				java.time.ZonedDateTime expiration = java.time.ZonedDateTime
						.now(java.time.ZoneId.of("America/Sao_Paulo")).plusMinutes(15)
						.truncatedTo(java.time.temporal.ChronoUnit.MILLIS);

				// Formato rigoroso da API MP: yyyy-MM-dd'T'HH:mm:ss.SSSxxx (Ex:
				// 2026-03-19T05:44:49.000-03:00)
				formattedExpiration = expiration
						.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSxxx"));
				mpRequest.put("date_of_expiration", formattedExpiration);
				log.info("[MP-PAYMENT] Definindo expiração PIX (Offset): {}", formattedExpiration);
			}

			// SEGURANÇA (LGPD): Ofuscando logs de payload
			log.info(">>>> [MP-DEBUG] ENVIANDO PAYLOAD PARA MERCADO PAGO:");
			log.info(">>>> [MP-DEBUG] URL: {}", apiUrl);
			log.info(">>>> [MP-DEBUG] PAYLOAD: {}", obfuscatePayload(mpRequest));
			log.info(">>>> [MP-DEBUG] DEVICE_ID: {}", deviceId);

	String attemptId = coerceToString(request.get("attemptId"));
	if (attemptId != null && attemptId.matches(".*[\\r\\n\\u0000].*")) {
		log.warn("[MP-PAYMENT] attemptId contains control characters — rejecting for header safety");
		attemptId = null;
	}
	final String idempotencyKey = (orderId != null && attemptId != null && !attemptId.isBlank())
		? orderId + ":" + attemptId
		: (orderId != null ? orderId : UUID.randomUUID().toString());

			Map mpResponse;
			mpResponse = restClient.post().uri(apiUrl).headers(headers -> {
				headers.setContentType(MediaType.APPLICATION_JSON);
				headers.setBearerAuth(accessToken);
				headers.set("X-Idempotency-Key", idempotencyKey);
				if (deviceId != null && !deviceId.isBlank()) {
					log.info("[MP-PAYMENT] Definindo X-Meli-Session-Id: {}", deviceId);
					headers.set("X-Meli-Session-Id", deviceId);
				} else {
					log.warn("[MP-PAYMENT] DeviceId AUSENTE - Isso pode causar erro 500 create_ti");
				}
			}).body(mpRequest).retrieve().onStatus(HttpStatusCode::isError, (requestObj, responseObj) -> {
				byte[] body = responseObj.getBody().readAllBytes();
				String responseBody = new String(body);
				log.error(">>>> [MP-ERROR] API Return: {} - Body: {}", responseObj.getStatusCode(), responseBody);

				// Tentar lançar uma exceção com mais detalhes estruturados se possível
				throw new RuntimeException("Mercado Pago API Error: " + responseObj.getStatusCode() + " - " + responseBody);
			}).body(Map.class);

	Map<String, Object> result = new HashMap<>();
	if (mpResponse != null) {
		result.put("status", mpResponse.get("status"));
		result.put("status_detail", mpResponse.get("status_detail"));
		// MP retorna "id" como Long; força String para o contrato downstream (PaymentService).
		Object mpId = mpResponse.get("id");
		result.put("external_id", mpId != null ? mpId.toString() : null);
		// Normaliza o map "card" para que todos os valores sejam String,
		// evitando ClassCastException downstream quando PaymentService faz
		// cardData.get("id") — MP retorna card.id como Long, não String.
		if (mpResponse.get("card") instanceof Map<?, ?> rawCard) {
			Map<String, Object> normalizedCard = new LinkedHashMap<>();
			for (Map.Entry<?, ?> entry : rawCard.entrySet()) {
				String cardKey = entry.getKey() != null ? entry.getKey().toString() : null;
				Object cardValue = entry.getValue();
				normalizedCard.put(cardKey, cardValue != null ? cardValue.toString() : null);
			}
			result.put("card", normalizedCard);
		} else {
			result.put("card", mpResponse.get("card"));
		}

            if (mpResponse.get("point_of_interaction") instanceof Map pointOfInteraction
                    && pointOfInteraction.get("transaction_data") instanceof Map transactionData) {
                result.put("qr_code", transactionData.get("qr_code"));
                result.put("qr_code_base64", transactionData.get("qr_code_base64"));
            }

            // transaction_details.total_paid_amount = valor efetivamente cobrado (com juros de parcelamento).
            // transaction_amount = valor base (sem juros). Usado pelo webhook para persistir paidAmount correto.
            if (mpResponse.get("transaction_details") instanceof Map<?, ?> txDetails) {
                Object totalPaidAmount = txDetails.get("total_paid_amount");
                if (totalPaidAmount != null) {
                    result.put("total_paid_amount", totalPaidAmount);
                }
            }

            result.put("installments", mpResponse.get("installments"));
        }

            result.put("date_of_expiration", formattedExpiration);
			return result;
    } catch (IllegalArgumentException exception) {
      throw exception;
    } catch (Exception exception) {
      log.error("[MP-PAYMENT] Falha crítica", exception);
      return Map.of("error", true, "message", exception.getMessage());
    }
  }

	/**
	 * Obfuscates sensitive fields in the payload for safe logging (LGPD compliance).
	 * Masks: token, payer.email, payer.identification.number,
	 * payer.phone.number (keep last 2 digits),
	 * payer.address.street_name/street_number → "***",
	 * payer.address.zip_code (keep first 5, mask rest),
	 * additional_info.shipments.receiver_address (same rules as payer.address).
	 *
	 * @param payload the MP request payload map
	 * @return string representation with sensitive fields masked
	 */
	private String obfuscatePayload(Map<String, Object> payload) {
	if (payload == null)
		return "null";
	try {
		Map<String, Object> copy = new HashMap<>(payload);
		if (copy.containsKey("token"))
			copy.put("token", "***");

		if (copy.get("payer") instanceof Map payer) {
			Map<String, Object> payerCopy = new HashMap<>(payer);
			if (payerCopy.containsKey("email"))
				payerCopy.put("email", obfuscateString(payerCopy.get("email")));
			if (payerCopy.get("identification") instanceof Map ident) {
				Map<String, Object> identCopy = new HashMap<>(ident);
				if (identCopy.containsKey("number"))
					identCopy.put("number", "***");
				payerCopy.put("identification", identCopy);
			}
			if (payerCopy.get("phone") instanceof Map phone) {
				Map<String, Object> phoneCopy = new HashMap<>(phone);
				if (phoneCopy.get("number") instanceof String phoneNum) {
					phoneCopy.put("number", obfuscatePhone(phoneNum));
				}
				payerCopy.put("phone", phoneCopy);
			}
			if (payerCopy.get("address") instanceof Map address) {
				Map<String, Object> addressCopy = new HashMap<>(address);
				obfuscateAddressFields(addressCopy);
				payerCopy.put("address", addressCopy);
			}
			copy.put("payer", payerCopy);
		}

		if (copy.get("additional_info") instanceof Map additionalInfo) {
			Map<String, Object> additionalInfoCopy = new HashMap<>(additionalInfo);
			if (additionalInfoCopy.get("shipments") instanceof Map shipments) {
				Map<String, Object> shipmentsCopy = new HashMap<>(shipments);
				if (shipmentsCopy.get("receiver_address") instanceof Map receiverAddr) {
					Map<String, Object> receiverAddrCopy = new HashMap<>(receiverAddr);
					obfuscateAddressFields(receiverAddrCopy);
					shipmentsCopy.put("receiver_address", receiverAddrCopy);
				}
				additionalInfoCopy.put("shipments", shipmentsCopy);
			}
			copy.put("additional_info", additionalInfoCopy);
		}
		return copy.toString();
	} catch (Exception exception) {
		return "[Error obfuscating]";
	}
	}

	/**
	 * Masks address fields for LGPD: street_name and street_number → "***",
	 * zip_code → keep first 5 chars + "-***".
	 *
	 * @param address the address map to obfuscate in-place
	 */
	private void obfuscateAddressFields(Map<String, Object> address) {
	if (address.containsKey("street_name"))
		address.put("street_name", "***");
	if (address.containsKey("street_number"))
		address.put("street_number", "***");
	if (address.get("zip_code") instanceof String zipCode) {
		address.put("zip_code", obfuscateZipCode(zipCode));
	}
	}

	/**
	 * Masks a phone number keeping only the last 2 digits.
	 * Example: "912345678" → "*******78".
	 *
	 * @param phone the phone number string
	 * @return masked phone with only last 2 digits visible
	 */
	private String obfuscatePhone(String phone) {
	if (phone == null || phone.length() <= 2)
		return "***";
	return "*".repeat(phone.length() - 2) + phone.substring(phone.length() - 2);
	}

	/**
	 * Masks a zip code keeping the first 5 characters visible.
	 * Example: "01310-100" → "01310-***", "01310" → "01310-***".
	 *
	 * @param zipCode the zip code string
	 * @return masked zip code with first 5 chars visible
	 */
	private String obfuscateZipCode(String zipCode) {
	if (zipCode == null || zipCode.isEmpty())
		return "***";
	String base = zipCode.length() >= 5 ? zipCode.substring(0, 5) : zipCode;
	return base + "-***";
	}

	private String obfuscateString(Object value) {
		if (value == null)
			return null;
		String stringValue = value.toString();
		if (stringValue.length() < 4)
			return "***";
		return stringValue.substring(0, 3) + "***" + stringValue.substring(stringValue.length() - 1);
	}

	private BigDecimal coerceToBigDecimal(Object value) {
		if (value == null)
			return BigDecimal.ZERO;
		if (value instanceof BigDecimal)
			return (BigDecimal) value;
		if (value instanceof Number)
			return BigDecimal.valueOf(((Number) value).doubleValue());
		try {
			return new BigDecimal(value.toString());
		} catch (Exception exception) {
			return BigDecimal.ZERO;
		}
	}

	private String coerceToString(Object value) {
		return value == null ? null : value.toString();
	}

private Map<String, Object> executeGet(Map<String, Object> request) {
    try {
      String accessToken = getAccessToken();
      String paymentId = (String) request.get("paymentId");
      String apiUrl = getBaseUrl() + "/v1/payments/" + paymentId;

log.info("[MP-GET] Consultando pagamento: {}", paymentId);

      return restClient.get().uri(apiUrl).headers(headers -> headers.setBearerAuth(accessToken)).retrieve()
					.onStatus(HttpStatusCode::isError, (requestObj, responseObj) -> {
						String responseBody = "";
						try {
							responseBody = new String(responseObj.getBody().readAllBytes());
						} catch (Exception ignore) {
						}
						throw new RuntimeException(
								"Mercado Pago API Get Error: " + responseObj.getStatusCode() + " - " + responseBody);
					}).body(Map.class);
		} catch (Exception exception) {
			log.error("[MP-GET] Erro ao buscar pagamento {}", request.get("paymentId"), exception);
			return Map.of("error", true, "message", exception.getMessage());
		}
	}

private Map<String, Object> executeSearch(Map<String, Object> request) {
    try {
      String accessToken = getAccessToken();
      String externalReference = (String) request.get("external_reference");
      String apiUrl = getBaseUrl() + "/v1/payments/search?external_reference=" + externalReference;

			Map<String, Object> result = new HashMap<>();
			if (externalReference == null || externalReference.isBlank()) {
				result.put("found", false);
				result.put("error", "External reference is missing");
				return result;
			}

			Map responseData = restClient.get().uri(apiUrl).headers(headers -> headers.setBearerAuth(accessToken)).retrieve()
					.onStatus(HttpStatusCode::isError, (requestObj, responseObj) -> {
						String responseBody = "";
						try {
							responseBody = new String(responseObj.getBody().readAllBytes());
						} catch (Exception ignore) {
						}
						throw new RuntimeException(
								"Mercado Pago API Search Error: " + responseObj.getStatusCode() + " - " + responseBody);
					}).body(Map.class);

			if (responseData != null && responseData.get("results") instanceof java.util.List results
					&& !results.isEmpty()) {
				// Pega o primeiro pagamento (geralmente o mais recente ou o único)
				Map<String, Object> payment = (Map<String, Object>) results.get(0);
				Object foundId = payment.get("id");
				result.put("external_id", foundId != null ? foundId.toString() : null);
				result.put("status", payment.get("status"));
				result.put("found", true);
			} else {
				result.put("found", false);
			}
			return result;
		} catch (Exception exception) {
			log.error("[MP-SEARCH] Erro", exception);
			return Map.of("error", true, "message", exception.getMessage());
		}
	}

	private Map<String, Object> executeRefund(Map<String, Object> request) {
		try {
			String accessToken = getAccessToken();
			String paymentId = (String) request.get("paymentId");
String apiUrl = getBaseUrl() + "/v1/payments/" + paymentId + "/refunds";

    Map mpResponse = restClient.post().uri(apiUrl).headers(headers -> headers.setBearerAuth(accessToken)).retrieve()
					.onStatus(HttpStatusCode::isError, (requestObj, responseObj) -> {
						String responseBody = "";
						try {
							responseBody = new String(responseObj.getBody().readAllBytes());
						} catch (Exception ignore) {
						}
						throw new RuntimeException(
								"Mercado Pago API Refund Error: " + responseObj.getStatusCode() + " - " + responseBody);
					}).body(Map.class);

			Map<String, Object> result = new HashMap<>();
			if (mpResponse != null) {
				result.put("status", mpResponse.get("status"));
				result.put("refund_id", mpResponse.get("id"));
			}
			return result;
		} catch (Exception exception) {
			log.error("[MP-REFUND] Erro", exception);
			return Map.of("error", true, "message", exception.getMessage());
		}
	}

	/**
	 * Returns the active Mercado Pago access token resolved from the {@code .env}
	 * via {@code app.mercadopago.mode}. There is no DB or per-request override:
	 * credentials are environment-controlled only.
	 */
	private String getAccessToken() {
		String activeToken = "sandbox".equalsIgnoreCase(mode) ? sandboxAccessToken : productionAccessToken;

		if (activeToken != null && !activeToken.isBlank()) {
			String masked = activeToken.length() > 10 ? activeToken.substring(0, 10) + "..." : "***";
			log.info("[MP-DRIVER] Usando credenciais de {}. Token: {}", mode.toUpperCase(), masked);
			return activeToken;
		}

		log.warn("[MP-DRIVER] Nenhum Access Token configurado para o modo {}", mode);
		return null;
	}

private String getBaseUrl() {
    return environment.getRequiredProperty("MP_API_URL");
}
}
