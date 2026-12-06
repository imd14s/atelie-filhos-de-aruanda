package com.atelie.ecommerce.application.service.fiscal;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.fiscal.gateway.FiscalInvoiceGateway;
import com.atelie.ecommerce.domain.fiscal.gateway.FiscalSettingsGateway;
import com.atelie.ecommerce.domain.fiscal.gateway.SefazGateway;
import com.atelie.ecommerce.domain.fiscal.gateway.VariantFiscalGateway;
import com.atelie.ecommerce.domain.fiscal.model.FiscalCertificate;
import com.atelie.ecommerce.domain.fiscal.model.FiscalDataValidator;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoice;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceSource;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceStatus;
import com.atelie.ecommerce.domain.fiscal.model.FiscalSettings;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceDraft;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceItem;
import com.atelie.ecommerce.domain.fiscal.model.MissingFiscalField;
import com.atelie.ecommerce.domain.fiscal.model.SefazOutcome;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;

/**
 * Casos de uso de emissão, cancelamento e consulta de NF-e.
 *
 * <p>
 * Nenhum método mantém transação aberta durante a chamada à Sefaz: o número é
 * reservado em transação própria, o registro "em processamento" é gravado antes
 * do envio e o resultado é gravado depois. Um índice único no banco impede duas
 * notas vivas para a mesma venda.
 * </p>
 */
@Service
public class InvoiceEmissionService {

	/** Caminho do DANFE usado como link da nota no pedido. */
	public static final String DANFE_PATH = "/api/admin/fiscal/invoices/%s/danfe";

	private static final Logger LOGGER = LoggerFactory.getLogger(InvoiceEmissionService.class);
	private static final int MIN_CANCEL_REASON = 15;
	private static final int MAX_CANCEL_REASON = 255;

	private final FiscalSettingsGateway settingsGateway;
	private final FiscalInvoiceGateway invoiceGateway;
	private final SefazGateway sefazGateway;
	private final VariantFiscalGateway variantFiscalGateway;
	private final InvoiceDraftService draftService;
	private final OrderRepository orderRepository;
	private final AuditService auditService;

	/**
	 * Cria o serviço.
	 *
	 * @param settingsGateway      configuração fiscal
	 * @param invoiceGateway       notas emitidas
	 * @param sefazGateway         comunicação com a Sefaz
	 * @param variantFiscalGateway dados fiscais das variantes
	 * @param draftService         preparação de rascunhos
	 * @param orderRepository      pedidos
	 * @param auditService         auditoria
	 */
	public InvoiceEmissionService(FiscalSettingsGateway settingsGateway, FiscalInvoiceGateway invoiceGateway,
			SefazGateway sefazGateway, VariantFiscalGateway variantFiscalGateway, InvoiceDraftService draftService,
			OrderRepository orderRepository, AuditService auditService) {
		this.settingsGateway = settingsGateway;
		this.invoiceGateway = invoiceGateway;
		this.sefazGateway = sefazGateway;
		this.variantFiscalGateway = variantFiscalGateway;
		this.draftService = draftService;
		this.orderRepository = orderRepository;
		this.auditService = auditService;
	}

	/**
	 * Emite a NF-e de uma venda.
	 *
	 * @param requestedDraft rascunho completado pelo admin (ou montado
	 *                       automaticamente)
	 * @param principal      admin que solicitou (nulo na emissão automática)
	 * @return nota com o resultado da Sefaz (autorizada, rejeitada ou com falha)
	 * @throws BusinessException quando faltarem dados obrigatórios
	 * @throws ConflictException quando a venda já tiver nota autorizada ou em
	 *                           processamento
	 */
	public FiscalInvoice emit(InvoiceDraft requestedDraft, UserPrincipal principal) {
		if (requestedDraft == null || requestedDraft.sourceType() == null || requestedDraft.sourceId() == null) {
			throw new BusinessException("Informe a venda que será faturada.");
		}
		FiscalSettings settings = settingsGateway.findCurrent().orElseGet(FiscalSettings::defaults);
		OffsetDateTime issuedAt = OffsetDateTime.now(ZoneOffset.UTC);
		requireNoMissing(FiscalDataValidator.validateSettings(settings, issuedAt),
				"A configuração da nota fiscal está incompleta");
		InvoiceDraft draft = draftService.complete(requestedDraft);
		requireNoMissing(FiscalDataValidator.validateDraft(draft), "Faltam dados para emitir a nota");
		Optional<Order> order = requireBillableSource(draft);
		FiscalCertificate certificate = settingsGateway.findCertificate().orElseThrow(
				() -> new BusinessException("Não foi possível ler o certificado digital. Envie o certificado novamente."));

		String sourceReference = draft.sourceId().toString();
		List<FiscalInvoice> existing = invoiceGateway.findBySource(draft.sourceType(), sourceReference);
		ensureNoLiveInvoice(existing, settings);
		Optional<FiscalInvoice> retryable = existing.stream()
				.filter(invoice -> invoice.canRetry() && invoice.environment() == settings.environment()
						&& invoice.invoiceSeries() == settings.invoiceSeries())
				.findFirst();
		long invoiceNumber = retryable.map(FiscalInvoice::invoiceNumber)
				.orElseGet(settingsGateway::reserveNextInvoiceNumber);

		FiscalInvoice processing = saveProcessing(retryable.map(FiscalInvoice::id).orElse(null), draft, settings,
				invoiceNumber, issuedAt, principal);
		SefazOutcome outcome = sefazGateway.authorize(settings, certificate, draft, invoiceNumber, issuedAt);
		FiscalInvoice result = invoiceGateway.save(applyOutcome(processing, outcome));

		if (result.status() == FiscalInvoiceStatus.AUTHORIZED) {
			rememberNcm(draft.items());
			order.ifPresent(current -> {
				current.setInvoiceUrl(String.format(DANFE_PATH, result.id()));
				orderRepository.save(current);
			});
		}
		auditService.log(result.status() == FiscalInvoiceStatus.AUTHORIZED ? AuditAction.CREATE : AuditAction.WARN,
				AuditResource.FISCAL, result.id().toString(), describeEmission(result, draft), principal);
		return result;
	}

	/**
	 * Cancela uma NF-e autorizada.
	 *
	 * @param invoiceId nota
	 * @param reason    justificativa (15 a 255 caracteres)
	 * @param principal admin que cancelou
	 * @return nota atualizada
	 */
	public FiscalInvoice cancel(UUID invoiceId, String reason, UserPrincipal principal) {
		FiscalInvoice invoice = findById(invoiceId);
		if (invoice.status() != FiscalInvoiceStatus.AUTHORIZED) {
			throw new BusinessException("Só é possível cancelar uma nota autorizada.");
		}
		String justification = reason == null ? "" : reason.trim().replaceAll("\\s+", " ");
		if (justification.length() < MIN_CANCEL_REASON || justification.length() > MAX_CANCEL_REASON) {
			throw new BusinessException("A justificativa do cancelamento deve ter entre 15 e 255 caracteres.");
		}
		FiscalSettings settings = settingsGateway.findCurrent().orElseGet(FiscalSettings::defaults);
		if (settings.environment() != invoice.environment()) {
			throw new BusinessException("Volte o ambiente para " + describeEnvironment(invoice)
					+ " para cancelar esta nota.");
		}
		FiscalCertificate certificate = settingsGateway.findCertificate()
				.orElseThrow(() -> new BusinessException("Envie o certificado digital para cancelar a nota."));
		SefazOutcome outcome = sefazGateway.cancel(settings, certificate, invoice.accessKey(),
				invoice.protocolNumber(), justification);
		if (!outcome.success()) {
			auditService.log(AuditAction.WARN, AuditResource.FISCAL, invoiceId.toString(),
					"Cancelamento recusado: " + outcome.statusCode() + " - " + outcome.statusMessage(), principal);
			throw new BusinessException("A Sefaz não cancelou a nota: " + outcome.statusMessage());
		}
		FiscalInvoice canceled = invoiceGateway.save(new FiscalInvoice(invoice.id(), invoice.sourceType(),
				invoice.orderId(), invoice.manualSaleId(), invoice.sourceReference(), invoice.environment(),
				invoice.invoiceSeries(), invoice.invoiceNumber(), invoice.accessKey(), invoice.protocolNumber(),
				FiscalInvoiceStatus.CANCELED, outcome.statusCode(), outcome.statusMessage(), invoice.recipientName(),
				invoice.recipientDocument(), invoice.totalAmount(), invoice.authorizedXml(), invoice.draft(),
				invoice.issuedAt(), OffsetDateTime.now(ZoneOffset.UTC), justification, invoice.createdBy(),
				invoice.createdAt(), invoice.updatedAt()));
		if (invoice.orderId() != null) {
			orderRepository.findById(invoice.orderId().toString()).ifPresent(order -> {
				order.setInvoiceUrl(null);
				orderRepository.save(order);
			});
		}
		auditService.log(AuditAction.UPDATE, AuditResource.FISCAL, invoiceId.toString(),
				"NF-e " + invoice.invoiceNumber() + " cancelada. Motivo: " + justification, principal);
		return canceled;
	}

	/**
	 * Gera o DANFE (PDF) de uma nota autorizada ou cancelada.
	 *
	 * @param invoiceId nota
	 * @return bytes do PDF
	 */
	public byte[] danfe(UUID invoiceId) {
		FiscalInvoice invoice = findById(invoiceId);
		if (invoice.authorizedXml() == null) {
			throw new BusinessException("Esta nota não foi autorizada; não há DANFE.");
		}
		return sefazGateway.generateDanfe(invoice.authorizedXml());
	}

	/**
	 * Devolve o XML autorizado da nota.
	 *
	 * @param invoiceId nota
	 * @return XML nfeProc
	 */
	public String authorizedXml(UUID invoiceId) {
		FiscalInvoice invoice = findById(invoiceId);
		if (invoice.authorizedXml() == null) {
			throw new BusinessException("Esta nota não foi autorizada; não há XML.");
		}
		return invoice.authorizedXml();
	}

	/**
	 * Lista as notas emitidas.
	 *
	 * @param status   situação (nulo = todas)
	 * @param pageable paginação
	 * @return página de notas
	 */
	public Page<FiscalInvoice> list(FiscalInvoiceStatus status, Pageable pageable) {
		return invoiceGateway.search(status, pageable);
	}

	/**
	 * Lista as notas de uma venda.
	 *
	 * @param sourceType origem
	 * @param sourceId   identificador da venda
	 * @return notas da venda
	 */
	public List<FiscalInvoice> listBySource(FiscalInvoiceSource sourceType, UUID sourceId) {
		return invoiceGateway.findBySource(sourceType, sourceId.toString());
	}

	/**
	 * Busca uma nota ou lança "não encontrada".
	 *
	 * @param invoiceId nota
	 * @return nota
	 */
	public FiscalInvoice findById(UUID invoiceId) {
		return invoiceGateway.findById(invoiceId).orElseThrow(() -> new NotFoundException("Nota não encontrada."));
	}

	/**
	 * Confere se a venda existe e pode ser faturada.
	 *
	 * @param draft rascunho
	 * @return pedido (quando a origem for pedido)
	 */
	private Optional<Order> requireBillableSource(InvoiceDraft draft) {
		if (draft.sourceType() != FiscalInvoiceSource.ORDER) {
			return Optional.empty();
		}
		Order order = orderRepository.findById(draft.sourceId().toString())
				.orElseThrow(() -> new NotFoundException("Pedido não encontrado."));
		if (order.getStatus() == OrderStatus.PENDING || order.getStatus() == OrderStatus.CANCELED) {
			throw new BusinessException("Só é possível emitir nota de pedido pago.");
		}
		return Optional.of(order);
	}

	/**
	 * Impede uma segunda nota viva para a mesma venda no mesmo ambiente.
	 *
	 * @param existing notas da venda
	 * @param settings configuração atual
	 */
	private void ensureNoLiveInvoice(List<FiscalInvoice> existing, FiscalSettings settings) {
		boolean hasLive = existing.stream()
				.anyMatch(invoice -> invoice.environment() == settings.environment()
						&& (invoice.status() == FiscalInvoiceStatus.AUTHORIZED
								|| invoice.status() == FiscalInvoiceStatus.PROCESSING));
		if (hasLive) {
			throw new ConflictException("Esta venda já tem nota fiscal autorizada ou em processamento.");
		}
	}

	/**
	 * Grava a nota como "em processamento" antes de falar com a Sefaz.
	 *
	 * @param existingId    nota a reaproveitar (reenvio) ou nulo
	 * @param draft         rascunho
	 * @param settings      configuração
	 * @param invoiceNumber número
	 * @param issuedAt      emissão
	 * @param principal     solicitante
	 * @return nota gravada
	 */
	private FiscalInvoice saveProcessing(UUID existingId, InvoiceDraft draft, FiscalSettings settings,
			long invoiceNumber, OffsetDateTime issuedAt, UserPrincipal principal) {
		boolean isOrder = draft.sourceType() == FiscalInvoiceSource.ORDER;
		FiscalInvoice processing = new FiscalInvoice(existingId, draft.sourceType(),
				isOrder ? draft.sourceId() : null, isOrder ? null : draft.sourceId(), draft.sourceId().toString(),
				settings.environment(), settings.invoiceSeries(), invoiceNumber, null, null,
				FiscalInvoiceStatus.PROCESSING, null, "Enviando para a Sefaz", draft.recipient().name(),
				FiscalDataValidator.digitsOnly(draft.recipient().document()), draft.invoiceTotal(), null, draft,
				issuedAt, null, null, principal == null ? "Emissão automática" : principal.getEmail(), null, null);
		try {
			return invoiceGateway.save(processing);
		} catch (DataIntegrityViolationException exception) {
			throw new ConflictException("Esta venda já tem nota fiscal em processamento.");
		}
	}

	/**
	 * Aplica o resultado da Sefaz na nota.
	 *
	 * @param processing nota em processamento
	 * @param outcome    resultado da Sefaz
	 * @return nota atualizada (ainda não gravada)
	 */
	private FiscalInvoice applyOutcome(FiscalInvoice processing, SefazOutcome outcome) {
		FiscalInvoiceStatus status;
		if (outcome.success()) {
			status = FiscalInvoiceStatus.AUTHORIZED;
		} else if (outcome.communication()) {
			status = FiscalInvoiceStatus.REJECTED;
		} else {
			status = FiscalInvoiceStatus.FAILED;
		}
		return new FiscalInvoice(processing.id(), processing.sourceType(), processing.orderId(),
				processing.manualSaleId(), processing.sourceReference(), processing.environment(),
				processing.invoiceSeries(), processing.invoiceNumber(), outcome.accessKey(), outcome.protocol(), status,
				outcome.statusCode(), outcome.statusMessage(), processing.recipientName(),
				processing.recipientDocument(), processing.totalAmount(), outcome.xmlContent(), processing.draft(),
				processing.issuedAt(), null, null, processing.createdBy(), processing.createdAt(),
				processing.updatedAt());
	}

	/**
	 * Lembra nas variantes o NCM usado na nota autorizada.
	 *
	 * @param items itens da nota
	 */
	private void rememberNcm(List<InvoiceItem> items) {
		for (InvoiceItem item : items) {
			if (item.variantId() == null) {
				continue;
			}
			try {
				variantFiscalGateway.updateNcm(item.variantId(), FiscalDataValidator.digitsOnly(item.ncmCode()));
			} catch (RuntimeException exception) {
				LOGGER.warn("Não foi possível lembrar o NCM da variante {}: {}", item.variantId(),
						exception.getMessage());
			}
		}
	}

	/**
	 * Lança exceção de negócio quando houver pendências.
	 *
	 * @param missing pendências
	 * @param prefix  início da mensagem
	 */
	private static void requireNoMissing(List<MissingFiscalField> missing, String prefix) {
		if (!missing.isEmpty()) {
			throw new BusinessException(prefix + ": "
					+ missing.stream().map(MissingFiscalField::message).collect(Collectors.joining(" ")));
		}
	}

	/**
	 * Descreve a emissão para a auditoria.
	 *
	 * @param invoice nota
	 * @param draft   rascunho
	 * @return texto
	 */
	private static String describeEmission(FiscalInvoice invoice, InvoiceDraft draft) {
		BigDecimal total = invoice.totalAmount();
		return "NF-e " + invoice.invoiceNumber() + " (série " + invoice.invoiceSeries() + ", "
				+ invoice.environment() + ") de " + draft.sourceLabel() + ": " + invoice.status() + " - "
				+ invoice.statusCode() + " " + invoice.statusMessage() + ". Total R$ " + total;
	}

	/**
	 * Descreve o ambiente de uma nota em linguagem de negócio.
	 *
	 * @param invoice nota
	 * @return "homologação" ou "produção"
	 */
	private static String describeEnvironment(FiscalInvoice invoice) {
		return invoice.environment() == com.atelie.ecommerce.domain.fiscal.model.FiscalEnvironment.PRODUCTION
				? "produção"
				: "homologação";
	}
}
