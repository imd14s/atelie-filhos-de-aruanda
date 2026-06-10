package com.atelie.ecommerce.application.service.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.atelie.ecommerce.domain.config.gateway.AiConfigGateway;
import com.atelie.ecommerce.domain.config.model.AiConfig;
import com.atelie.ecommerce.infrastructure.security.EncryptionUtility;

class AiConfigServiceTest {

	private AiConfigGateway gateway;
	private EncryptionUtility encryptionUtility;
	private AiConfigService service;

	@BeforeEach
	void setUp() {
		gateway = mock(AiConfigGateway.class);
		encryptionUtility = new EncryptionUtility("0123456789abcdef0123456789abcdef", "0123456789abcdef");
		service = new AiConfigService(gateway, encryptionUtility);
		when(gateway.save(any(AiConfig.class))).thenAnswer(invocation -> invocation.getArgument(0));
	}

	@Test
	@DisplayName("Salva o Service Account CRIPTOGRAFADO (nunca em texto puro) e decripta de volta")
	void encryptsServiceAccountOnSave() {
		String plainJson = "{\"type\":\"service_account\",\"private_key\":\"abc\"}";
		AiConfig config = AiConfig.builder().nomeIa("Gemini").provider("vertex").build();

		service.saveConfig(config, plainJson);

		ArgumentCaptor<AiConfig> captor = ArgumentCaptor.forClass(AiConfig.class);
		org.mockito.Mockito.verify(gateway).save(captor.capture());
		String stored = captor.getValue().getServiceAccountJsonEnc();
		assertNotNull(stored);
		assertNotEquals(plainJson, stored, "o segredo não pode ser gravado em texto puro");
		assertEquals(plainJson, encryptionUtility.decrypt(stored), "deve decriptar de volta ao original");
		assertEquals(plainJson, service.getDecryptedServiceAccountJson(captor.getValue()));
	}

	@Test
	@DisplayName("Rotação parcial: sem novo JSON, preserva a credencial já salva")
	void preservesExistingSecretWhenBlank() {
		String existingEnc = encryptionUtility.encrypt("{\"old\":true}");
		when(gateway.findByNomeIa("Gemini"))
				.thenReturn(Optional.of(AiConfig.builder().nomeIa("Gemini").serviceAccountJsonEnc(existingEnc).build()));

		AiConfig config = AiConfig.builder().nomeIa("Gemini").provider("vertex").projectId("p").build();
		service.saveConfig(config, "   ");

		ArgumentCaptor<AiConfig> captor = ArgumentCaptor.forClass(AiConfig.class);
		org.mockito.Mockito.verify(gateway).save(captor.capture());
		assertEquals(existingEnc, captor.getValue().getServiceAccountJsonEnc());
	}
}
