package com.atelie.ecommerce.application.service.fiscal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.fiscal.FiscalFixtures;
import com.atelie.ecommerce.domain.fiscal.gateway.FiscalSettingsGateway;
import com.atelie.ecommerce.domain.fiscal.gateway.SefazGateway;
import com.atelie.ecommerce.domain.fiscal.model.FiscalCertificateInfo;
import com.atelie.ecommerce.domain.fiscal.model.FiscalEnvironment;
import com.atelie.ecommerce.domain.fiscal.model.FiscalSettings;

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
	private AuditService auditService;

	private FiscalSettingsService service;

	/**
	 * Cria o serviço com configuração pronta.
	 */
	@BeforeEach
	void setUp() {
		service = new FiscalSettingsService(settingsGateway, sefazGateway, auditService);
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
	@DisplayName("F05: salvar altera só os dados da nota; o emitente continua o do cadastro da empresa")
	void update_ShouldKeepIssuerFromCompany() {
		when(settingsGateway.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		FiscalSettings ready = FiscalFixtures.readySettings(FiscalEnvironment.HOMOLOGATION);
		FiscalSettings requested = new FiscalSettings(null, true, FiscalEnvironment.PRODUCTION, 2, 50L, "OUTRA",
				null, "99888777000166", null, null, null, "3406.00.00", null, null, false, null, null, null);

		service.update(requested, null);

		ArgumentCaptor<FiscalSettings> captor = ArgumentCaptor.forClass(FiscalSettings.class);
		verify(settingsGateway).save(captor.capture());
		FiscalSettings saved = captor.getValue();
		assertEquals(ready.legalName(), saved.legalName());
		assertEquals(FiscalFixtures.VALID_CNPJ, saved.companyDocument());
		assertEquals("34060000", saved.defaultNcm());
		assertEquals(2, saved.invoiceSeries());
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
}
