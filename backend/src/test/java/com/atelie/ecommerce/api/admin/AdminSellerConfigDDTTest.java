package com.atelie.ecommerce.api.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import com.atelie.ecommerce.api.admin.mapper.AdminOrderMapper;
import com.atelie.ecommerce.application.service.company.CompanyProfileService;
import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.shipping.MelhorEnvioAdminService;

/**
 * Testes da gravação da configuração de envio: dados da empresa vão para o
 * cadastro da empresa e o registro de envio guarda só o que é do frete.
 */
@ExtendWith(MockitoExtension.class)
class AdminSellerConfigDDTTest {

	@Mock
	private OrderService orderService;
	@Mock
	private AdminOrderMapper orderMapper;
	@Mock
	private MelhorEnvioAdminService melhorEnvioAdminService;
	@Mock
	private DynamicConfigService configService;
	@Mock
	private CompanyProfileService companyProfileService;

	private AdminOrderController controller;

	/**
	 * Cria o controller com dependências simuladas.
	 */
	@BeforeEach
	void setUp() {
		controller = new AdminOrderController(orderService, orderMapper, melhorEnvioAdminService, configService,
				companyProfileService);
	}

	@Test
	@DisplayName("S01: salvar só o modelo de envio preserva as chaves já gravadas e não grava dados da empresa")
	@SuppressWarnings("unchecked")
	void saveSellerConfig_ShouldKeepShippingKeysOnly() {
		when(configService.getMap(eq("MELHOR_ENVIO_SELLER"), anyMap()))
				.thenReturn(Map.of("dceKey", "abc", "name", "Antigo", "cep", "01001000"));
		when(companyProfileService.shippingSender(anyMap())).thenReturn(
				Map.of("name", "Ateliê", "cep", "01001000", "company_document", "11222333000181"));
		Map<String, Object> request = new HashMap<>(Map.of("shippingModel", "NFE", "email", "x@y.com"));

		ResponseEntity<Map<String, String>> response = controller.saveSellerConfig(request, null);

		assertEquals(200, response.getStatusCode().value());
		ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
		verify(configService).saveMap(eq("MELHOR_ENVIO_SELLER"), captor.capture());
		Map<String, Object> saved = captor.getValue();
		assertEquals("NFE", saved.get("shippingModel"));
		assertEquals("abc", saved.get("dceKey"));
		assertFalse(saved.containsKey("name"));
		assertFalse(saved.containsKey("email"));
		verify(companyProfileService).applySenderFields(request, null);
	}

	@Test
	@DisplayName("S02: sem CEP da empresa o envio não é salvo e a mensagem aponta Configurações › Empresa")
	void saveSellerConfig_MissingCompanyData_ShouldFail() {
		when(configService.getMap(eq("MELHOR_ENVIO_SELLER"), anyMap())).thenReturn(Map.of());
		when(companyProfileService.shippingSender(anyMap())).thenReturn(Map.of("name", "Ateliê"));

		ResponseEntity<Map<String, String>> response = controller
				.saveSellerConfig(new HashMap<>(Map.of("shippingModel", "DCE")), null);

		assertEquals(400, response.getStatusCode().value());
		assertEquals(true, response.getBody().get("error").contains("Empresa"));
		verify(configService, never()).saveMap(any(), anyMap());
	}
}
