package com.atelie.ecommerce.application.service.ai;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.atelie.ecommerce.domain.exception.BusinessException;

class VertexCredentialProviderTest {

	private final VertexCredentialProvider provider = new VertexCredentialProvider();

	@Test
	@DisplayName("Service Account ausente lança erro de negócio claro")
	void blankServiceAccountFails() {
		assertThrows(BusinessException.class, () -> provider.getAccessToken(null));
		assertThrows(BusinessException.class, () -> provider.getAccessToken("   "));
	}

	@Test
	@DisplayName("Service Account inválido (JSON ruim) falha ao mintar o token")
	void invalidServiceAccountFails() {
		assertThrows(BusinessException.class, () -> provider.getAccessToken("{\"type\":\"service_account\"}"));
	}
}
