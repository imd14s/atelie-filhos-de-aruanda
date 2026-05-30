package com.atelie.ecommerce.application.service.payment;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Optional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class MercadoPagoSecurityService {

	private static final Logger log = LoggerFactory.getLogger(MercadoPagoSecurityService.class);

	private static final String[] REQUEST_ID_HEADERS = {"x-request-id", "x-original-request-id",
			"x-forwarded-request-id", "x-mercadopago-request-id"};

	@Value("${app.mercadopago.webhook-secret:}")
	private String webhookSecret;

	private final ServiceProviderConfigGateway configGateway;

	private final ObjectMapper objectMapper;

	public MercadoPagoSecurityService(ServiceProviderConfigGateway configGateway, ObjectMapper objectMapper) {
		this.configGateway = configGateway;
		this.objectMapper = objectMapper;
	}

	public boolean validateSignature(String dataId, String requestId, String signatureHeader) {
		if (signatureHeader == null || requestId == null || dataId == null) {
			log.warn(
					"[SECURITY] Missing required fields for signature validation. dataId={}, requestId={}, signature={}",
					dataId, requestId, signatureHeader != null ? "PRESENT" : "MISSING");
			return false;
		}

		if (containsInvalidCharacters(dataId)) {
			log.warn("[SECURITY] dataId contains invalid characters (null byte or newline). dataId={}", dataId);
			return false;
		}
		if (containsInvalidCharacters(requestId)) {
			log.warn("[SECURITY] requestId contains invalid characters (null byte or newline). requestId={}",
					requestId);
			return false;
		}

		String normalizedDataId = dataId.trim().toLowerCase();
		String normalizedRequestId = requestId.trim();

		return validateHmac(normalizedDataId, normalizedRequestId, signatureHeader);
	}

	public SignatureValidationResult validateSignatureWithFallbacks(HttpServletRequest request, String dataId,
			String signatureHeader) {

		String resolvedRequestId = resolveRequestId(request);
		boolean signaturePresent = signatureHeader != null && !signatureHeader.isBlank();
		boolean requestIdPresent = resolvedRequestId != null && !resolvedRequestId.isBlank();

		if (!signaturePresent || !requestIdPresent || dataId == null) {
			if (dataId == null) {
				log.warn("[WEBHOOK] No dataId available — cannot validate signature.");
				return new SignatureValidationResult(false, false, resolvedRequestId);
			}
			log.warn(
					"[WEBHOOK] Missing signature or requestId headers. signature={}, requestId={}. "
							+ "Possible proxy header stripping. Falling back to zero-trust (API validation).",
					signaturePresent ? "PRESENT" : "MISSING", requestIdPresent ? "PRESENT" : "MISSING");
			return new SignatureValidationResult(false, false, resolvedRequestId);
		}

		if (containsInvalidCharacters(dataId)) {
			log.warn("[SECURITY] dataId contains invalid characters (null byte or newline). dataId={}", dataId);
			return new SignatureValidationResult(false, false, resolvedRequestId);
		}
		if (containsInvalidCharacters(resolvedRequestId)) {
			log.warn("[SECURITY] requestId contains invalid characters. requestId={}", resolvedRequestId);
			return new SignatureValidationResult(false, false, resolvedRequestId);
		}

		String normalizedDataId = dataId.trim().toLowerCase();
		String normalizedRequestId = resolvedRequestId.trim();

		boolean hmacValid = validateHmac(normalizedDataId, normalizedRequestId, signatureHeader);
		return new SignatureValidationResult(hmacValid, hmacValid, resolvedRequestId);
	}

	public String resolveRequestId(HttpServletRequest request) {
		for (String headerName : REQUEST_ID_HEADERS) {
			String value = request.getHeader(headerName);
			if (value != null && !value.isBlank()) {
				log.debug("[WEBHOOK] Resolved requestId from header: {}", headerName);
				return value;
			}
		}
		return null;
	}

	public String resolveWebhookSecret(boolean isLiveMode) {
		String dynamicSecret = fetchSecretFromDatabase(isLiveMode);
		if (dynamicSecret != null && !dynamicSecret.isBlank()) {
			return dynamicSecret;
		}
		if (webhookSecret != null && !webhookSecret.isBlank()) {
			return webhookSecret;
		}
		log.error("[SECURITY] Webhook secret NOT configured (neither database nor @Value).");
		return null;
	}

	boolean validateHmac(String normalizedDataId, String normalizedRequestId, String signatureHeader) {
		try {
			String secret = resolveWebhookSecret(true);
			if (secret == null || secret.isBlank()) {
				log.error("[SECURITY] Webhook secret NOT configured. Rejecting webhook for security.");
				return false;
			}

			String[] signatureParts = signatureHeader.split(",");
			String timestamp = null;
			String hashVersion = null;
			for (String signaturePart : signatureParts) {
				String trimmed = signaturePart.trim();
				if (trimmed.startsWith("ts="))
					timestamp = trimmed.substring(3).trim();
				else if (trimmed.startsWith("v1="))
					hashVersion = trimmed.substring(3).trim();
			}

			if (timestamp == null || hashVersion == null) {
				log.warn("[SECURITY] Malformed x-signature header: {}", signatureHeader);
				return false;
			}

			String manifest = "id:" + normalizedDataId + ";request-id:" + normalizedRequestId + ";ts:" + timestamp
					+ ";";

			Mac sha256HMAC = Mac.getInstance("HmacSHA256");
			sha256HMAC.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			byte[] hashBytes = sha256HMAC.doFinal(manifest.getBytes(StandardCharsets.UTF_8));

			StringBuilder hexString = new StringBuilder();
			for (byte hashByte : hashBytes) {
				String hexValue = Integer.toHexString(0xff & hashByte);
				if (hexValue.length() == 1)
					hexString.append('0');
				hexString.append(hexValue);
			}

			boolean isValid = hexString.toString().equalsIgnoreCase(hashVersion);

			if (isValid) {
				try {
					long tsLong = Long.parseLong(timestamp);
					long currentTime = System.currentTimeMillis() / 1000;
					if (Math.abs(currentTime - tsLong) > 300) {
						log.warn("[SECURITY] Replay attack detected or clock out of sync. ts={}, now={}", tsLong,
								currentTime);
						return false;
					}
				} catch (NumberFormatException exception) {
					log.warn("[SECURITY] Invalid timestamp format in signature: {}", timestamp);
					return false;
				}
			}

			if (!isValid) {
				log.error("[SECURITY] Signature mismatch! dataId={}, manifest={}", normalizedDataId, manifest);
			}
			return isValid;

		} catch (NoSuchAlgorithmException | InvalidKeyException exception) {
			throw new BusinessException("Security algorithm error during signature validation", exception);
		}
	}

	private String fetchSecretFromDatabase(boolean isLiveMode) {
		try {
			String environment = isLiveMode ? "PRODUCTION" : "SANDBOX";
			Optional<String> configJson = configGateway.findConfigJson("MERCADO_PAGO", environment);
			if (configJson.isEmpty()) {
				configJson = configGateway.findConfigJson("MERCADO_PAGO", "PRODUCTION");
			}
			if (configJson.isPresent()) {
				JsonNode root = objectMapper.readTree(configJson.get());
				JsonNode credentialsBase = isLiveMode ? root.path("production_credentials")
						: root.path("test_credentials");
				String secret = credentialsBase.path("webhookSecret").asText(null);
				if (secret != null && !secret.isBlank()) {
					log.debug("[WEBHOOK] Resolved webhook secret from database (environment={})", environment);
					return secret;
				}
			}
		} catch (Exception exception) {
			log.error("[WEBHOOK] Error fetching webhook secret from database: {}", exception.getMessage());
		}
		return null;
	}

	private boolean containsInvalidCharacters(String value) {
		return value.indexOf('\0') >= 0 || value.indexOf('\n') >= 0;
	}

	public record SignatureValidationResult(boolean hmacVerified, boolean isTrusted, String resolvedRequestId) {
	}
}
