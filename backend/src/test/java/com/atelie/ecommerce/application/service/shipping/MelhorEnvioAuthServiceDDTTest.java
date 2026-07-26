package com.atelie.ecommerce.application.service.shipping;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderConfigRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderConfigEntity;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;
import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;
import com.fasterxml.jackson.databind.ObjectMapper;

public class MelhorEnvioAuthServiceDDTTest {

	private MelhorEnvioAuthService service;
	private MelhorEnvioClient clientMock;
	private JpaServiceProviderConfigRepository configRepoMock;
	private JpaServiceProviderRepository providerRepoMock;
	private ObjectMapper objectMapper;

	@BeforeEach
	void setUp() {
		clientMock = mock(MelhorEnvioClient.class);
		configRepoMock = mock(JpaServiceProviderConfigRepository.class);
		providerRepoMock = mock(JpaServiceProviderRepository.class);
		objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();

		service = new MelhorEnvioAuthService(clientMock, providerRepoMock, configRepoMock, objectMapper);
	}

	record MelhorEnvioAuthScenario(String description, String initialJsonConfig, Map<String, Object> mockClientResponse,
			LocalDateTime mockedNowDate, String expectedToken, boolean expectClientCall, boolean expectException,
			String expectedExceptionMessage) {
	}

	static Stream<MelhorEnvioAuthScenario> provideScenarios() {
		LocalDateTime now = LocalDateTime.now();
		String validFuture = now.plusMinutes(10).toString();
		String expiredPast = now.minusMinutes(10).toString();

		return Stream.of(new MelhorEnvioAuthScenario("Token válido, sem chamada externa", """
				{
				  "mode": "sandbox",
				  "accessToken": "TOKEN_VALIDO_123",
				  "refreshToken": "REFRESH_123",
				  "expiresAt": "%s",
				  "client_id": "CLIENT_X",
				  "client_secret": "SECRET_Y"
				}
				""".formatted(validFuture), null, now, "TOKEN_VALIDO_123", false, false, null),
				new MelhorEnvioAuthScenario("Token expirado, com credenciais válidas, renova", """
						{
						  "mode": "sandbox",
						  "accessToken": "TOKEN_EXPIRADO",
						  "refreshToken": "REFRESH_VELHO",
						  "expiresAt": "%s",
						  "client_id": "CLIENT_X",
						  "client_secret": "SECRET_Y"
						}
						""".formatted(expiredPast),
						Map.of("access_token", "NOVO_TOKEN_RENOVADO", "refresh_token", "NOVO_REFRESH_TOKEN",
								"expires_in", 3600),
						now, "NOVO_TOKEN_RENOVADO", true, false, null),
				new MelhorEnvioAuthScenario(
						"Token expirado (se O-Auth) com credenciais ausentes, retorna token estático original", """
								{
								  "mode": "sandbox",
								  "accessToken": "TOKEN_EXPIRADO",
								  "refreshToken": "REFRESH_VELHO",
								  "expiresAt": "%s",
								  "client_secret": "SECRET_Y"
								}
								""".formatted(expiredPast), null, now, "TOKEN_EXPIRADO", false, false, null));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("provideScenarios")
	@DisplayName("DDT: Validação de Recuperação e Atualização de Tokens Restritos a Config JSON")
	void testGetValidToken(MelhorEnvioAuthScenario scenario) throws Exception {
		UUID providerId = UUID.randomUUID();
		ServiceProviderEntity providerMock = new ServiceProviderEntity();
		providerMock.setId(providerId);

		ServiceProviderConfigEntity configEntityMock = new ServiceProviderConfigEntity();
		configEntityMock.setProviderId(providerId);
		configEntityMock.setConfigJson(scenario.initialJsonConfig());
		configEntityMock.setVersion(1);

		when(providerRepoMock.findByCode("MELHOR_ENVIO")).thenReturn(Optional.of(providerMock));
		when(configRepoMock.findTopByProviderIdAndEnvironmentIgnoreCaseOrderByVersionDesc(providerId, "PRODUCTION"))
				.thenReturn(Optional.of(configEntityMock));

		if (scenario.expectClientCall() && scenario.mockClientResponse() != null) {
			when(clientMock.refreshToken(anyString(), anyString(), anyString(), anyString()))
					.thenReturn(scenario.mockClientResponse());
		}

		if (scenario.expectException()) {
			assertThatThrownBy(() -> service.getValidToken("Melhor Envio")).isInstanceOf(RuntimeException.class)
					.hasMessageContaining(scenario.expectedExceptionMessage());
			verify(clientMock, never()).refreshToken(anyString(), anyString(), anyString(), anyString());
		} else {
			String token = service.getValidToken("Melhor Envio");
			assertThat(token).isEqualTo(scenario.expectedToken());

			if (scenario.expectClientCall()) {
				verify(clientMock, times(1)).refreshToken(anyString(), eq("CLIENT_X"), eq("SECRET_Y"),
						eq("REFRESH_VELHO"));
				verify(configRepoMock, times(1)).save(any(ServiceProviderConfigEntity.class));
			} else {
				verify(clientMock, never()).refreshToken(anyString(), anyString(), anyString(), anyString());
				verify(configRepoMock, never()).save(any());
			}
		}
	}

	// ========================================================================
	// Fallback: sem config no banco, usando apiKey estática
	// ========================================================================

	@Test
	@DisplayName("FT01: Sem config no banco com apiKey estática — retorna apiKey")
	void noConfig_WithApiKey_ShouldReturnApiKey() throws Exception {
		when(providerRepoMock.findByCode("MELHOR_ENVIO")).thenReturn(Optional.empty());

		var apiKeyField = MelhorEnvioAuthService.class.getDeclaredField("apiKey");
		apiKeyField.setAccessible(true);
		apiKeyField.set(service, "STATIC_API_KEY");

		String token = service.getValidToken("Melhor Envio");

		assertThat(token).isEqualTo("STATIC_API_KEY");
		verify(clientMock, never()).refreshToken(anyString(), anyString(), anyString(), anyString());
	}

	@Test
	@DisplayName("FT02: Sem config no banco e sem apiKey — lança exceção")
	void noConfig_WithoutApiKey_ShouldThrow() {
		when(providerRepoMock.findByCode("MELHOR_ENVIO")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.getValidToken("Melhor Envio"))
				.isInstanceOf(RuntimeException.class)
				.hasMessageContaining("Token");
	}

	@Test
	@DisplayName("FT03: Config com JSON inválido — fallback para apiKey")
	void invalidJsonConfig_ShouldFallbackToApiKey() throws Exception {
		UUID providerId = UUID.randomUUID();
		ServiceProviderEntity providerMock = new ServiceProviderEntity();
		providerMock.setId(providerId);

		ServiceProviderConfigEntity configEntityMock = new ServiceProviderConfigEntity();
		configEntityMock.setProviderId(providerId);
		configEntityMock.setConfigJson("{invalid json}");
		configEntityMock.setVersion(1);

		when(providerRepoMock.findByCode("MELHOR_ENVIO")).thenReturn(Optional.of(providerMock));
		when(configRepoMock.findTopByProviderIdAndEnvironmentIgnoreCaseOrderByVersionDesc(providerId, "PRODUCTION"))
				.thenReturn(Optional.of(configEntityMock));

		var apiKeyField = MelhorEnvioAuthService.class.getDeclaredField("apiKey");
		apiKeyField.setAccessible(true);
		apiKeyField.set(service, "FALLBACK_KEY");

		String token = service.getValidToken("Melhor Envio");

		assertThat(token).isEqualTo("FALLBACK_KEY");
	}

	@Test
	@DisplayName("FT04: Config sem accessToken — fallback para apiKey")
	void configWithoutAccessToken_ShouldFallbackToApiKey() throws Exception {
		UUID providerId = UUID.randomUUID();
		ServiceProviderEntity providerMock = new ServiceProviderEntity();
		providerMock.setId(providerId);

		ServiceProviderConfigEntity configEntityMock = new ServiceProviderConfigEntity();
		configEntityMock.setProviderId(providerId);
		configEntityMock.setConfigJson("""
				{
				  "mode": "sandbox",
				  "client_id": "CLIENT_X"
				}
				""");
		configEntityMock.setVersion(1);

		when(providerRepoMock.findByCode("MELHOR_ENVIO")).thenReturn(Optional.of(providerMock));
		when(configRepoMock.findTopByProviderIdAndEnvironmentIgnoreCaseOrderByVersionDesc(providerId, "PRODUCTION"))
				.thenReturn(Optional.of(configEntityMock));

		var apiKeyField = MelhorEnvioAuthService.class.getDeclaredField("apiKey");
		apiKeyField.setAccessible(true);
		apiKeyField.set(service, "FALLBACK_KEY");

		String token = service.getValidToken("Melhor Envio");

		assertThat(token).isEqualTo("FALLBACK_KEY");
	}

	@Test
	@DisplayName("FT05: Refresh token falha — retorna token expirado original")
	void refreshTokenFails_ShouldReturnExpiredToken() throws Exception {
		LocalDateTime now = LocalDateTime.now();
		String expiredPast = now.minusMinutes(10).toString();

		UUID providerId = UUID.randomUUID();
		ServiceProviderEntity providerMock = new ServiceProviderEntity();
		providerMock.setId(providerId);

		ServiceProviderConfigEntity configEntityMock = new ServiceProviderConfigEntity();
		configEntityMock.setProviderId(providerId);
		configEntityMock.setConfigJson("""
				{
				  "accessToken": "TOKEN_EXPIRADO",
				  "refreshToken": "REFRESH_VELHO",
				  "expiresAt": "%s",
				  "client_id": "CLIENT_X",
				  "client_secret": "SECRET_Y"
				}
				""".formatted(expiredPast));
		configEntityMock.setVersion(1);

		when(providerRepoMock.findByCode("MELHOR_ENVIO")).thenReturn(Optional.of(providerMock));
		when(configRepoMock.findTopByProviderIdAndEnvironmentIgnoreCaseOrderByVersionDesc(providerId, "PRODUCTION"))
				.thenReturn(Optional.of(configEntityMock));

		when(clientMock.refreshToken(anyString(), anyString(), anyString(), anyString()))
				.thenThrow(new RuntimeException("Network error"));

		String token = service.getValidToken("Melhor Envio");

		assertThat(token).isEqualTo("TOKEN_EXPIRADO");
		verify(configRepoMock, never()).save(any());
	}

	@Test
	@DisplayName("FT06: Config JSON sem campo expiresAt — token válido sem refresh")
	void configWithoutExpiresAt_ShouldNotRefresh() throws Exception {
		UUID providerId = UUID.randomUUID();
		ServiceProviderEntity providerMock = new ServiceProviderEntity();
		providerMock.setId(providerId);

		ServiceProviderConfigEntity configEntityMock = new ServiceProviderConfigEntity();
		configEntityMock.setProviderId(providerId);
		configEntityMock.setConfigJson("""
				{
				  "accessToken": "TOKEN_SEM_EXPIRACAO",
				  "refreshToken": "REFRESH_123",
				  "client_id": "CLIENT_X",
				  "client_secret": "SECRET_Y"
				}
				""");
		configEntityMock.setVersion(1);

		when(providerRepoMock.findByCode("MELHOR_ENVIO")).thenReturn(Optional.of(providerMock));
		when(configRepoMock.findTopByProviderIdAndEnvironmentIgnoreCaseOrderByVersionDesc(providerId, "PRODUCTION"))
				.thenReturn(Optional.of(configEntityMock));

		String token = service.getValidToken("Melhor Envio");

		assertThat(token).isEqualTo("TOKEN_SEM_EXPIRACAO");
		verify(clientMock, never()).refreshToken(anyString(), anyString(), anyString(), anyString());
	}
}
