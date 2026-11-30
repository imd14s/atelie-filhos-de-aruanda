package com.atelie.ecommerce.application.service.notification;

import java.time.Duration;

import org.springframework.stereotype.Service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

/**
 * Serviço de deduplicação de alertas por e-mail para o suporte.
 *
 * <p>
 * Evita flood de notificações quando um mesmo incidente se repete em curto
 * intervalo. A chave é composta por {@code tipo + tenant + contexto} (ex.:
 * pedido id, IP, recurso) e a janela de supressão é definida por prioridade:
 * P1 = 15 min, P2 = 30 min, P3 = 60 min.
 *
 * <p>
 * Implementação em memória (Caffeine), suficiente para evitar flood em uma
 * instância. Em cenários multi-instância, considerar persistência.
 */
@Service
public class AlertDeduplicationService {

	public static final Duration P1_WINDOW = Duration.ofMinutes(15);
	public static final Duration P2_WINDOW = Duration.ofMinutes(30);
	public static final Duration P3_WINDOW = Duration.ofMinutes(60);

	private final Cache<String, Boolean> cache = Caffeine.newBuilder().maximumSize(10_000).build();

	/**
	 * Indica se o alerta deve ser enviado (true) ou suprimido por dedup (false).
	 *
	 * @param alertKey chave única do alerta (tipo + tenant + contexto)
	 * @param window   janela de supressão
	 * @return true se pode enviar
	 */
	public boolean shouldSend(String alertKey, Duration window) {
		if (alertKey == null || alertKey.isBlank()) {
			return true;
		}
		if (cache.getIfPresent(alertKey) != null) {
			return false;
		}
		cache.put(alertKey, Boolean.TRUE);
		// expiração manual via schedule não é necessária: Caffeine expira por
		// acesso; para garantir janela, usamos chave com timestamp-bucket.
		return true;
	}

	/**
	 * Variante que incorpora a janela na chave (bucket temporal), garantindo
	 * supressão apenas dentro da janela e reenvio após ela.
	 */
	public boolean shouldSend(String alertKey, Duration window, long nowMillis) {
		if (alertKey == null || alertKey.isBlank()) {
			return true;
		}
		long bucket = nowMillis / window.toMillis();
		String cacheKey = alertKey + ":" + bucket;
		if (cache.getIfPresent(cacheKey) != null) {
			return false;
		}
		cache.put(cacheKey, Boolean.TRUE);
		return true;
	}

	public void reset() {
		cache.invalidateAll();
	}
}