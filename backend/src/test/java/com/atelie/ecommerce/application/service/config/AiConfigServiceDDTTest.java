package com.atelie.ecommerce.application.service.config;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.atelie.ecommerce.domain.config.gateway.AiConfigGateway;
import com.atelie.ecommerce.domain.config.model.AiConfig;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.infrastructure.security.EncryptionUtility;

@ExtendWith(MockitoExtension.class)
@DisplayName("[DDT] AiConfigService - Data-Driven Tests")
class AiConfigServiceDDTTest {

	@Mock
	private AiConfigGateway aiConfigGateway;

	@Mock
	private EncryptionUtility encryptionUtility;

	@InjectMocks
	private AiConfigService aiConfigService;

	@BeforeEach
	void setUp() {
		ReflectionTestUtils.setField(aiConfigService, "geminiApiKey", "test-api-key");
	}

	@Test
	@DisplayName("[CF] Get all configs should return list of configs")
	void getAllConfigs_ShouldReturnAll() {
		AiConfig config1 = AiConfig.builder().id(UUID.randomUUID()).nomeIa("Gemini")
				.prePrompt("You are a helpful assistant").build();

		AiConfig config2 = AiConfig.builder().id(UUID.randomUUID()).nomeIa("GPT-4")
				.prePrompt("You are a creative writer").build();

		when(aiConfigGateway.findAll()).thenReturn(List.of(config1, config2));

		List<AiConfig> result = aiConfigService.getAllConfigs();

		assertEquals(2, result.size());
		verify(aiConfigGateway).findAll();
	}

	@Test
	@DisplayName("[CF] Get config by name should return config when exists")
	void getConfigByName_ExistingName_ShouldReturnConfig() {
		AiConfig config = AiConfig.builder().id(UUID.randomUUID()).nomeIa("Gemini")
				.prePrompt("You are a helpful assistant").build();

		when(aiConfigGateway.findByNomeIa("Gemini")).thenReturn(Optional.of(config));

		Optional<AiConfig> result = aiConfigService.getConfigByName("Gemini");

		assertTrue(result.isPresent());
		assertEquals("Gemini", result.get().getNomeIa());
	}

	@Test
	@DisplayName("[CF] Get config by name should return empty when not exists")
	void getConfigByName_NonExistingName_ShouldReturnEmpty() {
		when(aiConfigGateway.findByNomeIa("NonExistent")).thenReturn(Optional.empty());

		Optional<AiConfig> result = aiConfigService.getConfigByName("NonExistent");

		assertTrue(result.isEmpty());
	}

	@Test
	@DisplayName("[CF] Get Gemini config should return when API key is set")
	void getGeminiConfig_WithApiKey_ShouldReturnConfig() {
		ReflectionTestUtils.setField(aiConfigService, "geminiApiKey", "real-api-key-12345");

		AiConfig result = aiConfigService.getGeminiConfig();

		assertNotNull(result);
		assertEquals("Gemini", result.getNomeIa());
	}

	@Test
	@DisplayName("[CF] Get Gemini config should fallback to DB when no API key")
	void getGeminiConfig_WithoutApiKey_ShouldFallbackToDb() {
		ReflectionTestUtils.setField(aiConfigService, "geminiApiKey", "");

		AiConfig dbConfig = AiConfig.builder().id(UUID.randomUUID()).nomeIa("Gemini")
				.prePrompt("You are a helpful assistant").build();

		when(aiConfigGateway.findByNomeIa("Gemini")).thenReturn(Optional.of(dbConfig));

		AiConfig result = aiConfigService.getGeminiConfig();

		assertNotNull(result);
		assertEquals("Gemini", result.getNomeIa());
	}

	@Test
	@DisplayName("[FE] Get Gemini config should throw when no API key and not in DB")
	void getGeminiConfig_NoApiKeyNotInDb_ShouldThrowException() {
		ReflectionTestUtils.setField(aiConfigService, "geminiApiKey", "");

		when(aiConfigGateway.findByNomeIa("Gemini")).thenReturn(Optional.empty());

		assertThrows(NotFoundException.class, () -> {
			aiConfigService.getGeminiConfig();
		});
	}

	@Test
	@DisplayName("[CF] Get Gemini API key should return key when set")
	void getGeminiApiKey_WhenSet_ShouldReturnKey() {
		ReflectionTestUtils.setField(aiConfigService, "geminiApiKey", "test-key-12345");

		String result = aiConfigService.getGeminiApiKey();

		assertEquals("test-key-12345", result);
	}

	@Test
	@DisplayName("[CF] Get Gemini API key should return null when not set")
	void getGeminiApiKey_WhenNotSet_ShouldReturnNull() {
		ReflectionTestUtils.setField(aiConfigService, "geminiApiKey", "");

		String result = aiConfigService.getGeminiApiKey();

		assertNull(result);
	}

	@Test
	@DisplayName("[CF] Save config should persist and return saved config")
	void saveConfig_ValidConfig_ShouldSaveAndReturn() {
		AiConfig config = AiConfig.builder().nomeIa("Claude").prePrompt("You are Claude").build();

		AiConfig savedConfig = AiConfig.builder().id(UUID.randomUUID()).nomeIa("Claude").prePrompt("You are Claude")
				.createdAt(LocalDateTime.now()).build();

		when(aiConfigGateway.save(config)).thenReturn(savedConfig);

		AiConfig result = aiConfigService.saveConfig(config);

		assertNotNull(result);
		assertNotNull(result.getId());
		assertEquals("Claude", result.getNomeIa());
		verify(aiConfigGateway).save(config);
	}

	@Test
	@DisplayName("[FE-REGRESSÃO] saveConfig com mesmo nomeIa REUSA o id existente (UPSERT, não duplica)")
	void saveConfig_ExistingNomeIa_ReusesIdAndPreservesServiceAccount() {
		UUID existingId = UUID.randomUUID();
		LocalDateTime existingCreatedAt = LocalDateTime.of(2026, 6, 10, 20, 35, 31);
		AiConfig existing = AiConfig.builder().id(existingId).nomeIa("Gemini")
				.serviceAccountJsonEnc("enc-sa").createdAt(existingCreatedAt).build();
		when(aiConfigGateway.findByNomeIa("Gemini")).thenReturn(Optional.of(existing));
		when(aiConfigGateway.save(any(AiConfig.class))).thenAnswer(invocation -> invocation.getArgument(0));

		// Request vindo da tela: SEM id, SEM created_at e SEM Service Account (rotação parcial).
		AiConfig incoming = AiConfig.builder().nomeIa("Gemini").blogPrePrompt("novo prompt de blog").build();
		aiConfigService.saveConfig(incoming, null);

		ArgumentCaptor<AiConfig> captor = ArgumentCaptor.forClass(AiConfig.class);
		verify(aiConfigGateway).save(captor.capture());
		assertEquals(existingId, captor.getValue().getId(),
				"deve reusar o id da config existente (UPDATE), não inserir uma duplicata");
		assertEquals("enc-sa", captor.getValue().getServiceAccountJsonEnc(),
				"deve preservar o Service Account já salvo quando o JSON vem em branco");
		assertEquals(existingCreatedAt, captor.getValue().getCreatedAt(),
				"deve preservar o created_at original (senão o UPDATE viola o NOT NULL)");
	}

	@Test
	@DisplayName("[CF] saveConfig sem config existente mantém id nulo (INSERT) e cifra o Service Account")
	void saveConfig_NoExisting_EncryptsProvidedServiceAccount() {
		when(aiConfigGateway.findByNomeIa("Gemini")).thenReturn(Optional.empty());
		when(encryptionUtility.encrypt("plain-sa")).thenReturn("enc-sa");
		when(aiConfigGateway.save(any(AiConfig.class))).thenAnswer(invocation -> invocation.getArgument(0));

		AiConfig incoming = AiConfig.builder().nomeIa("Gemini").build();
		aiConfigService.saveConfig(incoming, "plain-sa");

		ArgumentCaptor<AiConfig> captor = ArgumentCaptor.forClass(AiConfig.class);
		verify(aiConfigGateway).save(captor.capture());
		assertNull(captor.getValue().getId(), "sem config existente, mantém id nulo (INSERT novo)");
		assertEquals("enc-sa", captor.getValue().getServiceAccountJsonEnc());
	}

	@Test
	@DisplayName("[BC] Empty list should return empty")
	void getAllConfigs_EmptyList_ShouldReturnEmpty() {
		when(aiConfigGateway.findAll()).thenReturn(List.of());

		List<AiConfig> result = aiConfigService.getAllConfigs();

		assertTrue(result.isEmpty());
	}
}
