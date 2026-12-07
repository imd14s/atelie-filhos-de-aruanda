package com.atelie.ecommerce.api.admin;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.admin.mapper.AdminOrderMapper;
import com.atelie.ecommerce.application.dto.admin.AdminOrderSummaryResponse;
import com.atelie.ecommerce.application.dto.shipping.AdminOrderShippingRequest;
import com.atelie.ecommerce.application.dto.shipping.MelhorEnvioBalanceResponse;
import com.atelie.ecommerce.application.dto.shipping.MelhorEnvioCancelRequest;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.company.CompanyProfileService;
import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.shipping.MelhorEnvioAdminService;
import com.atelie.ecommerce.domain.order.model.Order;

@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrderController {

	private final OrderService orderService;
	private final AdminOrderMapper orderMapper;
	private final MelhorEnvioAdminService melhorEnvioAdminService;
	private final DynamicConfigService dynamicConfigService;
	private final CompanyProfileService companyProfileService;

	@GetMapping
	public ResponseEntity<Page<AdminOrderSummaryResponse>> listOrders(Pageable pageable) {
		return ResponseEntity.ok(orderService.getAllOrders(pageable).map(orderMapper::toSummaryResponse));
	}

	@PostMapping("/{id}/refunds")
	public ResponseEntity<AdminOrderSummaryResponse> refund(@PathVariable UUID id,
			@AuthenticationPrincipal UserPrincipal principal) {
		Order order = orderService.refundOrder(id, principal);
		return ResponseEntity.ok(orderMapper.toSummaryResponse(order));
	}

	@PostMapping("/{id}/labels")
	public ResponseEntity<Void> generateLabel(@PathVariable UUID id) {
		orderService.generateShippingLabel(id);
		return ResponseEntity.noContent().build();
	}

	@PatchMapping("/{id}/shipping")
	public ResponseEntity<AdminOrderSummaryResponse> updateShipping(@PathVariable UUID id,
			@RequestBody AdminOrderShippingRequest request) {
		Order order = orderService.updateOrderShipping(id, request.trackingCode(), request.labelUrlCustom());
		return ResponseEntity.ok(orderMapper.toSummaryResponse(order));
	}

	@GetMapping("/melhor-envio/balance")
	public ResponseEntity<MelhorEnvioBalanceResponse> getBalance() {
		BigDecimal balance = melhorEnvioAdminService.getBalance();
		String currency = melhorEnvioAdminService.getBalanceCurrency();
		return ResponseEntity.ok(new MelhorEnvioBalanceResponse(balance, currency));
	}

	@GetMapping("/{id}/melhor-envio/balance")
	public ResponseEntity<MelhorEnvioBalanceResponse> getBalanceById(@PathVariable UUID id) {
		return getBalance();
	}

	@PostMapping("/{id}/melhor-envio/generate")
	public ResponseEntity<Map<String, String>> generateShippingLabel(@PathVariable UUID id) {
		String labelUrl = orderService.generateShippingLabel(id);
		return ResponseEntity.ok(Map.of("labelUrl", labelUrl != null ? labelUrl : ""));
	}

	@GetMapping("/{id}/melhor-envio/print")
	public ResponseEntity<Map<String, String>> printLabel(@PathVariable UUID id,
			@RequestParam(defaultValue = "pdf") String format) {
		String externalId = orderService.getShippingExternalId(id);
		String url = melhorEnvioAdminService.printLabel(externalId, format);
		return ResponseEntity.ok(Map.of("url", url));
	}

	@PostMapping("/{id}/melhor-envio/preview")
	public ResponseEntity<Map<String, String>> previewLabel(@PathVariable UUID id) {
		String externalId = orderService.getShippingExternalId(id);
		String url = melhorEnvioAdminService.previewLabel(externalId);
		return ResponseEntity.ok(Map.of("url", url));
	}

	@PostMapping("/{id}/melhor-envio/cancel")
	public ResponseEntity<Void> cancelLabel(@PathVariable UUID id,
			@RequestBody MelhorEnvioCancelRequest request) {
		String externalId = orderService.getShippingExternalId(id);
		melhorEnvioAdminService.cancelLabel(externalId, request.description());
		orderService.clearLabelFields(id);
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/{id}/melhor-envio/tracking")
	public ResponseEntity<Map<String, Object>> getTracking(@PathVariable UUID id) {
		String externalId = orderService.getShippingExternalId(id);
		Map<String, Object> tracking = melhorEnvioAdminService.getTracking(externalId);
		return ResponseEntity.ok(tracking);
	}

	@GetMapping("/{id}/melhor-envio/dace")
	public ResponseEntity<Map<String, String>> printDace(@PathVariable UUID id,
			@RequestParam(defaultValue = "pdf") String format) {
		String externalId = orderService.getShippingExternalId(id);
		String url = melhorEnvioAdminService.printDace(externalId, format);
		return ResponseEntity.ok(Map.of("url", url));
	}

	/**
	 * Busca dados do remetente (usuário + endereços) da API do Melhor Envio.
	 * Usado pela página de configuração fiscal para pré-preencher os campos.
	 */
	@GetMapping("/melhor-envio/seller-info")
	public ResponseEntity<Map<String, Object>> getSellerInfo() {
		Map<String, Object> sellerInfo = melhorEnvioAdminService.getSellerInfo();
		return ResponseEntity.ok(sellerInfo);
	}

	/**
	 * Lista transportadoras disponíveis na conta Melhor Envio.
	 */
	@GetMapping("/melhor-envio/companies")
	public ResponseEntity<java.util.List<Map<String, Object>>> getCompanies() {
		return ResponseEntity.ok(melhorEnvioAdminService.getCompanies());
	}

	/**
	 * Salva a configuração de envio. Os dados do remetente (nome, documentos,
	 * endereço, contato) pertencem ao cadastro único da empresa e são gravados lá;
	 * o registro de envio guarda apenas o que é exclusivo do frete.
	 *
	 * @param config    dados de envio (e, por compatibilidade, do remetente)
	 * @param principal admin
	 * @return situação
	 */
	@PostMapping("/melhor-envio/seller-config")
	public ResponseEntity<Map<String, String>> saveSellerConfig(@RequestBody Map<String, Object> config,
			@AuthenticationPrincipal UserPrincipal principal) {
		// Preserva as chaves de envio já gravadas que não vieram neste pedido.
		Map<String, Object> shippingOnly = new java.util.HashMap<>(
				dynamicConfigService.getMap("MELHOR_ENVIO_SELLER", new java.util.HashMap<>()));
		shippingOnly.putAll(config);
		shippingOnly.keySet().removeAll(CompanyProfileService.SENDER_COMPANY_KEYS);
		Map<String, Object> effective = companyProfileService.shippingSender(new java.util.HashMap<>(config));
		String name = (String) effective.get("name");
		String cep = (String) effective.get("cep");
		if (name == null || name.isBlank()) {
			return ResponseEntity.badRequest()
					.body(Map.of("error", "Nome do remetente é obrigatório. Preencha em Configurações › Empresa."));
		}
		if (cep == null || cep.isBlank()) {
			return ResponseEntity.badRequest()
					.body(Map.of("error", "CEP do remetente é obrigatório. Preencha em Configurações › Empresa."));
		}
		String document = (String) effective.get("document");
		String companyDocument = (String) effective.get("company_document");
		if ((document == null || document.isBlank()) && (companyDocument == null || companyDocument.isBlank())) {
			return ResponseEntity.badRequest().body(
					Map.of("error", "CPF ou CNPJ do remetente é obrigatório. Preencha em Configurações › Empresa."));
		}
		companyProfileService.applySenderFields(config, principal);
		dynamicConfigService.saveMap("MELHOR_ENVIO_SELLER", shippingOnly);
		return ResponseEntity.ok(Map.of("status", "saved"));
	}

	/**
	 * Recupera o remetente do frete: dados da empresa + configuração de envio.
	 *
	 * @return remetente
	 */
	@GetMapping("/melhor-envio/seller-config")
	public ResponseEntity<Map<String, Object>> getSellerConfig() {
		java.util.Map<String, Object> defaultSeller = new java.util.HashMap<>();
		defaultSeller.put("name", "");
		defaultSeller.put("email", "");
		defaultSeller.put("cep", "");
		Map<String, Object> config = dynamicConfigService.getMap("MELHOR_ENVIO_SELLER", defaultSeller);
		return ResponseEntity.ok(companyProfileService.shippingSender(config));
	}
}
