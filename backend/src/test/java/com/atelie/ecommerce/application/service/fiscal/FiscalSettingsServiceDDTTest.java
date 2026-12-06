package com.atelie.ecommerce.application.service.fiscal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.fiscal.FiscalFixtures;
import com.atelie.ecommerce.domain.fiscal.gateway.CityCodeLookup;
import com.atelie.ecommerce.domain.fiscal.gateway.FiscalSettingsGateway;
import com.atelie.ecommerce.domain.fiscal.gateway.SefazGateway;
import com.atelie.ecommerce.domain.fiscal.model.FiscalCertificateInfo;
import com.atelie.ecommerce.domain.fiscal.model.FiscalEnvironment;
import com.atelie.ecommerce.domain.fiscal.model.FiscalSettings;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceAddress;

/**
 * Testes da configuração da NF-e: certificado A1, normalização e sugestões a
 * partir do remetente do frete.
 */
@ExtendWith(MockitoExtension.class)
class FiscalSettingsServiceDDTTest {

	@Mock
	private FiscalSettingsGateway settingsGateway;
	@Mock
	private SefazGateway sefazGateway;
	@Mock
	private CityCodeLookup cityCodeLookup;
	@Mock
	private DynamicConfigService configService;
	@Mock
	private AuditService auditService;

	private FiscalSettingsService service;

	/**
	 * Cria o serviço com configuração pronta.
	 */
	@BeforeEach
	void setUp() {
		service = new FiscalSettingsService(settingsGateway, sefazGateway, cityCodeLookup, configService,
				auditService);
		lenient().when(settingsGateway.findCurrent())
				.thenReturn(Optional.of(FiscalFixtures.readySettings(FiscalEnvironment.HOMOLOGATION)));
	}

	@Test
	@DisplayName("F01: certificado de outro CNPJ é recusado")
	void uploadCertificate_OtherCnpj_ShouldFail() {
		when(sefazGateway.readCertificate(any()))
				.thenReturn(new FiscalCertificateInfo("OUTRA:99888777000166", "99888777000166",
						FiscalFixtures.NOW.plusYears(1)));

		BusinessException exception = assertThrows(BusinessException.class,
				() -> service.uploadCertificate(new byte[] {1}, "senha", null));

		assertTrue(exception.getMessage().contains("outro CNPJ"));
		verify(settingsGateway, never()).saveCertificate(any(), any());
	}

	@Test
	@DisplayName("F02: certificado vencido é recusado")
	void uploadCertificate_Expired_ShouldFail() {
		when(sefazGateway.readCertificate(any())).thenReturn(new FiscalCertificateInfo("ATELIE",
				FiscalFixtures.VALID_CNPJ, java.time.OffsetDateTime.now().minusDays(1)));

		assertThrows(BusinessException.class, () -> service.uploadCertificate(new byte[] {1}, "senha", null));
		verify(settingsGateway, never()).saveCertificate(any(), any());
	}

	@Test
	@DisplayName("F03: senha errada vira mensagem amigável")
	void uploadCertificate_WrongPassword_ShouldFail() {
		when(sefazGateway.readCertificate(any())).thenThrow(new IllegalArgumentException("mac check failed"));

		BusinessException exception = assertThrows(BusinessException.class,
				() -> service.uploadCertificate(new byte[] {1}, "errada", null));

		assertTrue(exception.getMessage().contains("senha"));
	}

	@Test
	@DisplayName("F04: certificado válido do mesmo CNPJ é salvo e auditado")
	void uploadCertificate_Valid_ShouldSave() {
		FiscalCertificateInfo info = new FiscalCertificateInfo("ATELIE:" + FiscalFixtures.VALID_CNPJ,
				FiscalFixtures.VALID_CNPJ, java.time.OffsetDateTime.now().plusYears(1));
		when(sefazGateway.readCertificate(any())).thenReturn(info);

		service.uploadCertificate(new byte[] {1}, "senha", null);

		verify(settingsGateway).saveCertificate(any(), eq(info));
		verify(auditService).log(any(), any(), eq("fiscal-certificate"), any(), eq(null));
	}

	@Test
	@DisplayName("F05: salvar normaliza documentos e completa o IBGE pelo CEP")
	void update_ShouldNormalizeAndLookupIbge() {
		when(cityCodeLookup.findIbgeCodeByZipCode("01001000")).thenReturn(Optional.of("3550308"));
		when(settingsGateway.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		FiscalSettings ready = FiscalFixtures.readySettings(FiscalEnvironment.HOMOLOGATION);
		FiscalSettings requested = new FiscalSettings(null, true, FiscalEnvironment.PRODUCTION, 1, 50L,
				ready.legalName(), null, "11.222.333/0001-81", "123.456.789.012",
				new InvoiceAddress("Rua A", "1", null, "Centro", "São Paulo", null, "sp", "01001-000"), null, null,
				null, null, false, null, null, null);

		service.update(requested, null);

		ArgumentCaptor<FiscalSettings> captor = ArgumentCaptor.forClass(FiscalSettings.class);
		verify(settingsGateway).save(captor.capture());
		FiscalSettings saved = captor.getValue();
		assertEquals(FiscalFixtures.VALID_CNPJ, saved.companyDocument());
		assertEquals("123456789012", saved.stateRegistration());
		assertEquals("3550308", saved.address().cityIbgeCode());
		assertEquals("SP", saved.address().stateCode());
		assertEquals(FiscalSettings.DEFAULT_OPERATION_NATURE, saved.operationNature());
		assertTrue(saved.certificateConfigured(), "o certificado existente deve ser preservado");
	}

	@Test
	@DisplayName("F06: número inicial inválido é recusado")
	void update_InvalidNumber_ShouldFail() {
		FiscalSettings requested = new FiscalSettings(null, false, FiscalEnvironment.HOMOLOGATION, 1, 0L, null, null,
				null, null, null, null, null, null, null, false, null, null, null);

		assertThrows(BusinessException.class, () -> service.update(requested, null));
	}

	@Test
	@DisplayName("F07: configuração vazia sugere dados do remetente do frete")
	void currentSettings_Empty_ShouldSuggestSeller() {
		when(settingsGateway.findCurrent()).thenReturn(Optional.empty());
		when(configService.getMap(eq("MELHOR_ENVIO_SELLER"), anyMap())).thenReturn(Map.of("name", "Ateliê",
				"company_document", "11.222.333/0001-81", "state_register", "ISENTO", "cep", "01001-000", "city",
				"São Paulo", "state", "SP"));
		when(cityCodeLookup.findIbgeCodeByZipCode("01001000")).thenReturn(Optional.of("3550308"));

		FiscalSettings settings = service.currentSettings();

		assertEquals("Ateliê", settings.legalName());
		assertEquals(FiscalFixtures.VALID_CNPJ, settings.companyDocument());
		assertEquals(null, settings.stateRegistration());
		assertEquals("3550308", settings.address().cityIbgeCode());
	}
}
