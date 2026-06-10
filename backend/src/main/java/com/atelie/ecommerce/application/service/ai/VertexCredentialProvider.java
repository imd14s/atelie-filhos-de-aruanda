package com.atelie.ecommerce.application.service.ai;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.exception.BusinessException;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;

/**
 * Minta access tokens OAuth2 do Google Cloud a partir de um Service Account JSON,
 * para autenticar chamadas ao Vertex AI.
 *
 * <p>O token (válido ~1h) é cacheado em memória e chaveado pelo HASH do JSON: ao
 * rotacionar o Service Account (a cada 30 dias, via UI/DB), a chave muda, o cache
 * antigo é descartado e um novo token é mintado automaticamente — sem reiniciar a API.
 */
@Component
public class VertexCredentialProvider {

	/** Renova o token com 5 min de folga antes do vencimento. */
	private static final long REFRESH_SKEW_MS = 5 * 60 * 1000L;
	private static final String CLOUD_PLATFORM_SCOPE = "https://www.googleapis.com/auth/cloud-platform";

	private final ConcurrentHashMap<String, CachedToken> cache = new ConcurrentHashMap<>();

	/**
	 * Retorna um access token válido para o Service Account informado.
	 *
	 * @param serviceAccountJson Service Account JSON em texto puro (já decriptado).
	 * @return o valor do access token (Bearer).
	 */
	public String getAccessToken(String serviceAccountJson) {
		if (serviceAccountJson == null || serviceAccountJson.isBlank()) {
			throw new BusinessException("Service Account do Vertex não configurado.");
		}
		final String cacheKey = hash(serviceAccountJson);
		final long nowMs = System.currentTimeMillis();

		CachedToken cached = cache.get(cacheKey);
		if (cached != null && cached.expiresAtMs - REFRESH_SKEW_MS > nowMs) {
			return cached.token;
		}

		synchronized (this) {
			cached = cache.get(cacheKey);
			if (cached != null && cached.expiresAtMs - REFRESH_SKEW_MS > nowMs) {
				return cached.token;
			}
			String token = mintToken(serviceAccountJson, nowMs);
			// Descarta tokens de Service Accounts antigos (rotação) para não acumular memória.
			cache.keySet().removeIf(existingKey -> !existingKey.equals(cacheKey));
			return token;
		}
	}

	/** Faz o minto efetivo do token via GoogleCredentials e atualiza o cache. */
	private String mintToken(String serviceAccountJson, long nowMs) {
		try {
			GoogleCredentials credentials = GoogleCredentials
					.fromStream(new ByteArrayInputStream(serviceAccountJson.getBytes(StandardCharsets.UTF_8)))
					.createScoped(List.of(CLOUD_PLATFORM_SCOPE));
			credentials.refreshIfExpired();
			AccessToken accessToken = credentials.getAccessToken();
			if (accessToken == null) {
				credentials.refresh();
				accessToken = credentials.getAccessToken();
			}
			long expiresAt = accessToken.getExpirationTime() != null ? accessToken.getExpirationTime().getTime()
					: nowMs + 55 * 60 * 1000L;
			cache.put(hash(serviceAccountJson), new CachedToken(accessToken.getTokenValue(), expiresAt));
			return accessToken.getTokenValue();
		} catch (IOException exception) {
			throw new BusinessException(
					"Falha ao autenticar no Vertex (Service Account inválido ou sem permissão): " + exception.getMessage());
		}
	}

	/** Hash SHA-256 do JSON (identidade da credencial sem guardar o segredo cru no cache). */
	private String hash(String value) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (Exception exception) {
			return Integer.toHexString(value.hashCode());
		}
	}

	/** Token em cache com seu instante de expiração (epoch ms). */
	private static final class CachedToken {
		private final String token;
		private final long expiresAtMs;

		private CachedToken(String token, long expiresAtMs) {
			this.token = token;
			this.expiresAtMs = expiresAtMs;
		}
	}
}
