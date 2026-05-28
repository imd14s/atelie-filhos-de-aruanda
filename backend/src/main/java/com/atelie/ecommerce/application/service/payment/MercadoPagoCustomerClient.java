package com.atelie.ecommerce.application.service.payment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.payment.model.SavedCard;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Client para gerenciar Customers na API do Mercado Pago. */
@Service
public class MercadoPagoCustomerClient {

	private static final Logger log = LoggerFactory.getLogger(MercadoPagoCustomerClient.class);

	private final RestClient restClient;
	private final Environment environment;
	private final UserRepository userRepository;
	private final ObjectMapper objectMapper;

	@Value("${app.mercadopago.mode:sandbox}")
	private String mode;

	@Value("${app.mercadopago.sandbox.access-token:}")
	private String sandboxAccessToken;

	@Value("${app.mercadopago.production.access-token:}")
	private String productionAccessToken;

	public MercadoPagoCustomerClient(Environment environment, UserRepository userRepository, ObjectMapper objectMapper,
			RestClient.Builder restClientBuilder) {
		this.environment = environment;
		this.userRepository = userRepository;
		this.objectMapper = objectMapper;

		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(5000);
		factory.setReadTimeout(15000);

		this.restClient = restClientBuilder.requestFactory(factory).build();
	}

	protected RestClient getRestClient() {
		return this.restClient;
	}

	public String getOrCreateCustomerId(UUID userId) {
		if (userId == null)
			return null;
		return userRepository.findById(userId).map(this::getOrCreateCustomerId).orElse(null);
	}

	public String getOrCreateCustomerId(User user) {
		String accessToken = getAccessToken();
		if (accessToken == null)
			return null;
		String baseUrl = getBaseUrl();

		// mp_customer_id é específico de cada conta MP (sandbox != produção).
		// Valida que o ID cacheado ainda existe na conta atual antes de reusar;
		// se 404, limpa e recria — evita "Customer not found" ao trocar de modo.
		if (user.getMpCustomerId() != null && !user.getMpCustomerId().isBlank()) {
			if (isCustomerIdValid(user.getMpCustomerId(), accessToken, baseUrl)) {
				return user.getMpCustomerId();
			}
			log.warn("[MpCustomer] mp_customer_id {} não encontrado na conta {}; limpando e recriando.",
					user.getMpCustomerId(), mode);
			user.setMpCustomerId(null);
			userRepository.save(user);
		}

		// Tenta buscar por email
		try {
			JsonNode response = getRestClient().get().uri(baseUrl + "/v1/customers/search?email=" + user.getEmail())
					.headers(headers -> headers.setBearerAuth(accessToken)).retrieve().body(JsonNode.class);

			if (response != null && response.has("results") && response.get("results").isArray()
					&& response.get("results").size() > 0) {
				JsonNode results = response.get("results");
				if (results.get(0).has("id")) {
					String customerId = results.get(0).get("id").asText();
					user.setMpCustomerId(customerId);
					userRepository.save(user);
					return customerId;
				}
			}
		} catch (Exception exception) {
			log.warn("[MpCustomer] Busca falhou: {}", exception.getMessage());
		}

		// Cria novo customer
		try {
			Map<String, Object> body = new HashMap<>();
			body.put("email", user.getEmail());
			String name = user.getName() != null ? user.getName() : "Customer";
			String[] nameParts = name.split(" ");
			body.put("first_name", nameParts[0]);
			if (nameParts.length > 1)
				body.put("last_name", nameParts[nameParts.length - 1]);

			JsonNode createResponse = getRestClient().post().uri(baseUrl + "/v1/customers")
					.headers(headers -> headers.setBearerAuth(accessToken)).body(body).retrieve().body(JsonNode.class);

			if (createResponse != null && createResponse.has("id")) {
				String customerId = createResponse.get("id").asText();
				user.setMpCustomerId(customerId);
				userRepository.save(user);
				return customerId;
			}
		} catch (Exception exception) {
			log.error("[MpCustomer] Erro ao criar: {}", exception.getMessage());
		}

		return null;
	}

	public List<SavedCard> listCards(String customerId) {
		if (customerId == null || customerId.isBlank())
			return Collections.emptyList();
		String accessToken = getAccessToken();
		if (accessToken == null)
			return Collections.emptyList();

		try {
			JsonNode response = getRestClient().get().uri(getBaseUrl() + "/v1/customers/" + customerId + "/cards")
					.headers(headers -> headers.setBearerAuth(accessToken)).retrieve().body(JsonNode.class);

			if (response != null && response.isArray()) {
				List<SavedCard> cards = new ArrayList<>();
				for (JsonNode node : response) {
					cards.add(mapToSavedCard(node));
				}
				return cards;
			}
		} catch (Exception exception) {
			log.error("[MpCustomer] Erro ao listar cartoes: {}", exception.getMessage());
		}
		return Collections.emptyList();
	}

	public SavedCard saveCard(String customerId, String cardToken) {
		String accessToken = getAccessToken();
		if (accessToken == null)
			return SavedCard.builder().error(true).message("CONFIG_MISSING").build();

		try {
			JsonNode response = getRestClient().post().uri(getBaseUrl() + "/v1/customers/" + customerId + "/cards")
					.headers(headers -> headers.setBearerAuth(accessToken)).body(Map.of("token", cardToken)).retrieve()
					.body(JsonNode.class);

			return mapToSavedCard(response);
		} catch (RestClientResponseException responseException) {
			String responseBody = responseException.getResponseBodyAsString();
			log.error("[MpCustomer] Erro Mercado Pago (SaveCard): {} - {}", responseException.getStatusCode(), responseBody);
			try {
				JsonNode errorNode = objectMapper.readTree(responseBody);
				String message = "O Mercado Pago não pôde validar este cartão. Verifique os dados.";

				if (errorNode.has("cause") && errorNode.get("cause").isArray() && errorNode.get("cause").size() > 0) {
					message = errorNode.get("cause").get(0).path("description").asText(message);
				}

				return SavedCard.builder().error(true).message(message).build();
			} catch (Exception exception) {
				return SavedCard.builder().error(true).message("Erro na comunicação com o provedor de pagamento.")
						.build();
			}
		} catch (Exception exception) {
			log.error("[MpCustomer] Erro ao salvar cartao: {}", exception.getMessage());
			return SavedCard.builder().error(true).message(exception.getMessage()).build();
		}
	}

	private SavedCard mapToSavedCard(JsonNode node) {
		if (node == null || node.isMissingNode())
			return null;
		return SavedCard.builder().cardId(node.path("id").asText()).lastFourDigits(node.path("last_four_digits").asText())
				.issuerName(node.path("issuer").path("name").asText())
				.paymentMethodId(node.path("payment_method").path("id").asText())
				.thumbnail(node.path("payment_method").path("thumbnail").asText())
				.expirationMonth(node.path("expiration_month").asInt())
				.expirationYear(node.path("expiration_year").asInt()).build();
	}

	public String createCardToken(String customerId, String cardId, String securityCode) {
		if (customerId == null || cardId == null)
			return null;
		String accessToken = getAccessToken();
		if (accessToken == null)
			return null;

		try {
			Map<String, Object> body = new HashMap<>();
			body.put("card_id", cardId);

			if (securityCode != null && !securityCode.isBlank()) {
				body.put("security_code", securityCode);
			}

			log.info("[MpCustomer] Solicitando token de cartão para cardId: {}", cardId);

			JsonNode response = getRestClient().post().uri(getBaseUrl() + "/v1/card_tokens")
					.headers(headers -> headers.setBearerAuth(accessToken)).body(body).retrieve()
            .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(), (request, errorResponse) -> {
                String errorBody = new String(errorResponse.getBody().readAllBytes());
                log.error("[MpCustomer] Erro na API do Mercado Pago (Tokenização): {} - {}",
                    errorResponse.getStatusCode(), errorBody);
            }).body(JsonNode.class);

			if (response != null && response.has("id")) {
				return response.get("id").asText();
			} else {
				log.warn("[MpCustomer] Resposta da API sem 'id': {}", response);
			}
		} catch (Exception exception) {
			log.error("[MpCustomer] Erro ao criar token de cartao salvo: {}", exception.getMessage());
		}
		return null;
	}

	public void saveCardByEmail(String email, String cardToken) {
		userRepository.findByEmail(email).ifPresent(user -> {
			String customerId = getOrCreateCustomerId(user);
			if (customerId != null)
				saveCard(customerId, cardToken);
		});
	}

	public void deleteCard(String customerId, String cardId) {
		String accessToken = getAccessToken();
		if (accessToken == null)
			return;
		try {
			getRestClient().delete().uri(getBaseUrl() + "/v1/customers/" + customerId + "/cards/" + cardId)
					.headers(headers -> headers.setBearerAuth(accessToken)).retrieve().toBodilessEntity();
		} catch (Exception exception) {
			log.error("[MpCustomer] Erro ao deletar: {}", exception.getMessage());
		}
	}

	/**
	 * Verifica se um mp_customer_id existe na conta MP atualmente configurada.
	 * Retorna false apenas em 404 (customer ausente da conta); demais erros (rede,
	 * 5xx, etc.) retornam true para não invalidar o cache em instabilidade da API.
	 */
	private boolean isCustomerIdValid(String customerId, String accessToken, String baseUrl) {
		try {
			getRestClient().get().uri(baseUrl + "/v1/customers/" + customerId)
					.headers(headers -> headers.setBearerAuth(accessToken)).retrieve().body(JsonNode.class);
			return true;
		} catch (RestClientResponseException responseException) {
			if (responseException.getStatusCode().value() == 404) {
				return false;
			}
			log.warn("[MpCustomer] Falha ao validar customer {} (status {}): mantendo cache.", customerId,
					responseException.getStatusCode());
			return true;
		} catch (Exception exception) {
			log.warn("[MpCustomer] Erro ao validar customer {}: mantendo cache. {}", customerId, exception.getMessage());
			return true;
		}
	}

	private String getAccessToken() {
		String activeToken = "sandbox".equalsIgnoreCase(mode) ? sandboxAccessToken : productionAccessToken;

		if (activeToken != null && !activeToken.isBlank()) {
			String masked = activeToken.length() > 10 ? activeToken.substring(0, 10) + "..." : "***";
			log.info("[MP-CONFIG] Usando credenciais de {}. Token: {}", mode.toUpperCase(), masked);
			return activeToken;
		}

		log.warn("[MP-CONFIG] Nenhum Access Token configurado para o modo {}", mode);
		return null;
	}

	private String getBaseUrl() {
		return environment.getProperty("MP_API_URL", "https://api.mercadopago.com");
	}
}
