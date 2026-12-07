package com.atelie.ecommerce.application.service.company;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.company.gateway.CompanyProfileGateway;
import com.atelie.ecommerce.domain.company.model.CompanyAddress;
import com.atelie.ecommerce.domain.company.model.CompanyProfile;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.fiscal.gateway.CityCodeLookup;

/**
 * Testes do cadastro único da empresa: normalização, validação, remetente do
 * frete e compatibilidade com a tela antiga de envio.
 */
@ExtendWith(MockitoExtension.class)
class CompanyProfileServiceDDTTest {

	private static final String VALID_CNPJ = "11222333000181";
	private static final String VALID_CPF = "52998224725";

	@Mock
	private CompanyProfileGateway profileGateway;
	@Mock
	private CityCodeLookup cityCodeLookup;
	@Mock
	private AuditService auditService;

	private CompanyProfileService service;

	/**
	 * Cria o serviço; a gravação devolve o próprio cadastro.
	 */
	@BeforeEach
	void setUp() {
		service = new CompanyProfileService(profileGateway, cityCodeLookup, auditService);
		lenient().when(profileGateway.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		lenient().when(cityCodeLookup.findIbgeCodeByZipCode("01001000")).thenReturn(Optional.of("3550308"));
	}

	@Test
	@DisplayName("C01: salvar normaliza documentos, telefone, UF e completa o IBGE pelo CEP")
	void update_ShouldNormalize() {
		CompanyProfile requested = profile("11.222.333/0001-81", "529.982.247-25", "contato@Loja.com.br",
				"(11) 95273-2432", "https://loja.com.br");

		CompanyProfile saved = service.update(requested, null);

		assertEquals(VALID_CNPJ, saved.companyDocument());
		assertEquals(VALID_CPF, saved.ownerDocument());
		assertEquals("contato@loja.com.br", saved.contactEmail());
		assertEquals("11952732432", saved.phone());
		assertEquals("SP", saved.address().stateCode());
		assertEquals("01001000", saved.address().zipCode());
		assertEquals("3550308", saved.address().cityIbgeCode());
		verify(auditService).log(any(), any(), eq("company-profile"), any(), eq(null));
	}

	/**
	 * Cenários de dados inválidos.
	 *
	 * @return cenários
	 */
	static Stream<Arguments> invalidProfiles() {
		return Stream.of(Arguments.of("CNPJ com dígito errado", profile("11222333000182", null, null, null, null),
				"CNPJ inválido"),
				Arguments.of("CPF com dígito errado", profile(null, "52998224724", null, null, null),
						"CPF do responsável inválido"),
				Arguments.of("e-mail sem domínio", profile(null, null, "contato@", null, null),
						"E-mail de contato inválido"),
				Arguments.of("telefone sem DDD", profile(null, null, null, "95273-2432", null), "Telefone"),
				Arguments.of("site sem https", profile(null, null, null, null, "loja.com.br"), "Site"));
	}

	@ParameterizedTest(name = "C02: {0} é recusado")
	@MethodSource("invalidProfiles")
	void update_Invalid_ShouldFail(String scenario, CompanyProfile requested, String expectedMessage) {
		BusinessException exception = assertThrows(BusinessException.class, () -> service.update(requested, null));

		assertTrue(exception.getMessage().contains(expectedMessage), exception.getMessage());
		verify(profileGateway, never()).save(any());
	}

	@Test
	@DisplayName("C03: remetente do frete usa a empresa e mantém os dados exclusivos do envio")
	void shippingSender_ShouldMergeCompanyAndShippingData() {
		CompanyProfile stored = service.update(
				profile(VALID_CNPJ, VALID_CPF, "contato@loja.com.br", "11952732432", null), null);
		when(profileGateway.findCurrent()).thenReturn(Optional.of(stored));

		Map<String, Object> sender = service.shippingSender(Map.of("shippingModel", "DCE", "name", "Antigo"));

		assertEquals("Ateliê LTDA", sender.get("name"));
		assertEquals(VALID_CNPJ, sender.get("company_document"));
		assertEquals("ISENTO", sender.get("state_register"));
		assertEquals("01001000", sender.get("cep"));
		assertEquals("SP", sender.get("state"));
		assertEquals("DCE", sender.get("shippingModel"));
	}

	@Test
	@DisplayName("C04: sem cadastro preenchido, o remetente antigo continua valendo")
	void shippingSender_EmptyCompany_ShouldKeepLegacyValues() {
		when(profileGateway.findCurrent()).thenReturn(Optional.empty());

		Map<String, Object> sender = service.shippingSender(Map.of("name", "Antigo", "cep", "03613130"));

		assertEquals("Antigo", sender.get("name"));
		assertEquals("03613130", sender.get("cep"));
	}

	@Test
	@DisplayName("C05: tela antiga de frete grava os dados no cadastro da empresa (ISENTO vira vazio)")
	void applySenderFields_ShouldUpdateCompany() {
		when(profileGateway.findCurrent()).thenReturn(Optional.empty());
		Map<String, Object> sender = new HashMap<>(Map.of("name", "Ateliê", "company_document", VALID_CNPJ,
				"state_register", "ISENTO", "cep", "01001-000", "city", "São Paulo", "state", "sp",
				"shippingModel", "DCE"));

		service.applySenderFields(sender, null);

		ArgumentCaptor<CompanyProfile> captor = ArgumentCaptor.forClass(CompanyProfile.class);
		verify(profileGateway).save(captor.capture());
		assertEquals("Ateliê", captor.getValue().legalName());
		assertNull(captor.getValue().stateRegistration());
		assertEquals("3550308", captor.getValue().address().cityIbgeCode());
	}

	@Test
	@DisplayName("C06: falha ao ler o cadastro devolve cadastro vazio (e-mails e loja não quebram)")
	void current_ReadFailure_ShouldReturnEmpty() {
		when(profileGateway.findCurrent()).thenThrow(new IllegalStateException("banco fora"));

		assertNull(service.current().legalName());
	}

	/**
	 * Monta um cadastro em São Paulo com os campos variáveis informados.
	 *
	 * @param cnpj    CNPJ
	 * @param cpf     CPF
	 * @param email   e-mail
	 * @param phone   telefone
	 * @param siteUrl site
	 * @return cadastro
	 */
	private static CompanyProfile profile(String cnpj, String cpf, String email, String phone, String siteUrl) {
		return new CompanyProfile(null, "Ateliê LTDA", "Ateliê", cnpj, null, cpf,
				new CompanyAddress("Praça da Sé", "100", null, "Sé", "São Paulo", null, "sp", "01001-000"), email,
				phone, null, siteUrl, null, null, null, null, null, null);
	}
}
