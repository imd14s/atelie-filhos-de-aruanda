package com.atelie.ecommerce.api.admin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.atelie.ecommerce.api.admin.mapper.FiscalApiMapper;
import com.atelie.ecommerce.application.dto.fiscal.CancelInvoiceRequest;
import com.atelie.ecommerce.application.dto.fiscal.FiscalInvoiceResponse;
import com.atelie.ecommerce.application.dto.fiscal.FiscalSettingsRequest;
import com.atelie.ecommerce.application.dto.fiscal.FiscalSettingsResponse;
import com.atelie.ecommerce.application.dto.fiscal.InvoiceDraftPayload;
import com.atelie.ecommerce.application.dto.fiscal.InvoicePreparationResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.fiscal.FiscalSettingsService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceDraftService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceEmissionService;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoice;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceStatus;

/**
 * Endpoints administrativos da NF-e emitida direto na Sefaz: configuração,
 * certificado A1, preparação, emissão, consulta, DANFE/XML e cancelamento.
 */
@RestController
@RequestMapping("/api/admin/fiscal")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminFiscalController {

	private final FiscalSettingsService settingsService;
	private final InvoiceDraftService draftService;
	private final InvoiceEmissionService emissionService;
	private final FiscalApiMapper mapper;

	/**
	 * Lê a configuração da NF-e com as pendências para emitir.
	 *
	 * @return configuração
	 */
	@GetMapping("/settings")
	public ResponseEntity<FiscalSettingsResponse> getSettings() {
		return ResponseEntity.ok(mapper.toResponse(settingsService.currentSettings(), settingsService.readiness()));
	}

	/**
	 * Salva a configuração da NF-e.
	 *
	 * @param request   nova configuração
	 * @param principal admin
	 * @return configuração salva
	 */
	@PutMapping("/settings")
	public ResponseEntity<FiscalSettingsResponse> updateSettings(@Valid @RequestBody FiscalSettingsRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		settingsService.update(mapper.toDomain(request), principal);
		return getSettings();
	}

	/**
	 * Envia o certificado digital A1 (.pfx/.p12) com a senha.
	 *
	 * @param file      arquivo do certificado
	 * @param password  senha
	 * @param principal admin
	 * @return configuração atualizada
	 */
	@PostMapping(value = "/certificate", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<FiscalSettingsResponse> uploadCertificate(@RequestParam("file") MultipartFile file,
			@RequestParam("password") String password, @AuthenticationPrincipal UserPrincipal principal) {
		String fileName = file.getOriginalFilename() == null ? ""
				: file.getOriginalFilename().toLowerCase(Locale.ROOT);
		if (!fileName.endsWith(".pfx") && !fileName.endsWith(".p12")) {
			throw new BusinessException("Envie o certificado A1 no formato .pfx ou .p12.");
		}
		if (file.getSize() > FiscalSettingsService.MAX_CERTIFICATE_BYTES) {
			throw new BusinessException("O arquivo é grande demais para um certificado A1.");
		}
		try {
			settingsService.uploadCertificate(file.getBytes(), password, principal);
		} catch (IOException exception) {
			throw new BusinessException("Não foi possível ler o arquivo enviado.");
		}
		return getSettings();
	}

	/**
	 * Prepara a nota de um pedido online.
	 *
	 * @param orderId pedido
	 * @return rascunho e pendências
	 */
	@GetMapping("/drafts/order/{orderId}")
	public ResponseEntity<InvoicePreparationResponse> draftForOrder(@PathVariable UUID orderId) {
		return ResponseEntity.ok(mapper.toResponse(draftService.prepareForOrder(orderId)));
	}

	/**
	 * Prepara a nota de uma venda manual.
	 *
	 * @param saleId venda manual
	 * @return rascunho e pendências
	 */
	@GetMapping("/drafts/manual-sale/{saleId}")
	public ResponseEntity<InvoicePreparationResponse> draftForManualSale(@PathVariable UUID saleId) {
		return ResponseEntity.ok(mapper.toResponse(draftService.prepareForManualSale(saleId)));
	}

	/**
	 * Emite a NF-e com os dados completados pelo admin.
	 *
	 * @param request   dados da nota
	 * @param principal admin
	 * @return nota com o resultado da Sefaz
	 */
	@PostMapping("/invoices")
	public ResponseEntity<FiscalInvoiceResponse> emit(@Valid @RequestBody InvoiceDraftPayload request,
			@AuthenticationPrincipal UserPrincipal principal) {
		FiscalInvoice invoice = emissionService.emit(mapper.toDomain(request), principal);
		return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(invoice));
	}

	/**
	 * Lista as notas emitidas, mais recentes primeiro.
	 *
	 * @param status   filtro de situação (opcional)
	 * @param pageable paginação
	 * @return página de notas
	 */
	@GetMapping("/invoices")
	public ResponseEntity<Page<FiscalInvoiceResponse>> list(@RequestParam(required = false) String status,
			@PageableDefault(size = 20) Pageable pageable) {
		return ResponseEntity.ok(emissionService.list(parseStatus(status), pageable).map(mapper::toResponse));
	}

	/**
	 * Detalha uma nota.
	 *
	 * @param invoiceId nota
	 * @return nota
	 */
	@GetMapping("/invoices/{invoiceId}")
	public ResponseEntity<FiscalInvoiceResponse> get(@PathVariable UUID invoiceId) {
		return ResponseEntity.ok(mapper.toResponse(emissionService.findById(invoiceId)));
	}

	/**
	 * Gera o DANFE em PDF.
	 *
	 * @param invoiceId nota
	 * @return PDF
	 */
	@GetMapping("/invoices/{invoiceId}/danfe")
	public ResponseEntity<byte[]> danfe(@PathVariable UUID invoiceId) {
		FiscalInvoice invoice = emissionService.findById(invoiceId);
		byte[] pdfContent = emissionService.danfe(invoiceId);
		return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.inline().filename("danfe-" + fileKey(invoice) + ".pdf").build().toString())
				.body(pdfContent);
	}

	/**
	 * Baixa o XML autorizado.
	 *
	 * @param invoiceId nota
	 * @return XML
	 */
	@GetMapping("/invoices/{invoiceId}/xml")
	public ResponseEntity<byte[]> xml(@PathVariable UUID invoiceId) {
		FiscalInvoice invoice = emissionService.findById(invoiceId);
		byte[] content = emissionService.authorizedXml(invoiceId).getBytes(StandardCharsets.UTF_8);
		return ResponseEntity.ok().contentType(MediaType.APPLICATION_XML)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.attachment().filename(fileKey(invoice) + "-nfe.xml").build().toString())
				.body(content);
	}

	/**
	 * Cancela uma nota autorizada.
	 *
	 * @param invoiceId nota
	 * @param request   motivo
	 * @param principal admin
	 * @return nota cancelada
	 */
	@PostMapping("/invoices/{invoiceId}/cancel")
	public ResponseEntity<FiscalInvoiceResponse> cancel(@PathVariable UUID invoiceId,
			@Valid @RequestBody CancelInvoiceRequest request, @AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(mapper.toResponse(emissionService.cancel(invoiceId, request.reason(), principal)));
	}

	/**
	 * Converte o filtro de situação.
	 *
	 * @param status texto
	 * @return situação ou nulo
	 */
	private static FiscalInvoiceStatus parseStatus(String status) {
		if (status == null || status.isBlank()) {
			return null;
		}
		try {
			return FiscalInvoiceStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException exception) {
			throw new BusinessException("Situação inválida: " + status);
		}
	}

	/**
	 * Nome de arquivo da nota: chave de acesso ou série/número.
	 *
	 * @param invoice nota
	 * @return nome base do arquivo
	 */
	private static String fileKey(FiscalInvoice invoice) {
		return invoice.accessKey() != null ? invoice.accessKey()
				: invoice.invoiceSeries() + "-" + invoice.invoiceNumber();
	}
}
