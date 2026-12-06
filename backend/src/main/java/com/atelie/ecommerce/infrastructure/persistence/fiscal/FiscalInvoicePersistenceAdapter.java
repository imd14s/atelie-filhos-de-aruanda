package com.atelie.ecommerce.infrastructure.persistence.fiscal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.fiscal.gateway.FiscalInvoiceGateway;
import com.atelie.ecommerce.domain.fiscal.model.FiscalEnvironment;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoice;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceSource;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceStatus;
import com.atelie.ecommerce.infrastructure.persistence.fiscal.entity.FiscalInvoiceEntity;

/**
 * Adaptador JPA das notas fiscais emitidas.
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FiscalInvoicePersistenceAdapter implements FiscalInvoiceGateway {

	private final JpaFiscalInvoiceRepository repository;

	/**
	 * Grava (cria ou atualiza) a nota.
	 *
	 * @param invoice nota a gravar
	 * @return nota persistida
	 */
	@Override
	@Transactional
	public FiscalInvoice save(FiscalInvoice invoice) {
		FiscalInvoiceEntity entity = invoice.id() == null ? new FiscalInvoiceEntity()
				: repository.findById(invoice.id()).orElseGet(FiscalInvoiceEntity::new);
		entity.setInvoiceId(invoice.id() == null ? entity.getInvoiceId() : invoice.id());
		entity.setSourceType(invoice.sourceType().name());
		entity.setOrderId(invoice.orderId());
		entity.setManualSaleId(invoice.manualSaleId());
		entity.setSourceReference(invoice.sourceReference());
		entity.setEnvironment(invoice.environment().name());
		entity.setInvoiceSeries(invoice.invoiceSeries());
		entity.setInvoiceNumber(invoice.invoiceNumber());
		entity.setAccessKey(invoice.accessKey());
		entity.setProtocolNumber(invoice.protocolNumber());
		entity.setStatus(invoice.status().name());
		entity.setStatusCode(invoice.statusCode());
		entity.setStatusMessage(truncate(invoice.statusMessage(), 1000));
		entity.setRecipientName(truncate(invoice.recipientName(), 60));
		entity.setRecipientDocument(invoice.recipientDocument());
		entity.setTotalAmount(invoice.totalAmount());
		entity.setAuthorizedXml(invoice.authorizedXml());
		entity.setIssuedAt(invoice.issuedAt());
		entity.setCanceledAt(invoice.canceledAt());
		entity.setCancelReason(invoice.cancelReason());
		entity.setCreatedBy(invoice.createdBy());
		return toDomain(repository.saveAndFlush(entity));
	}

	/**
	 * Busca uma nota pelo identificador.
	 *
	 * @param invoiceId identificador
	 * @return nota ou vazio
	 */
	@Override
	public Optional<FiscalInvoice> findById(UUID invoiceId) {
		return repository.findById(invoiceId).map(this::toDomain);
	}

	/**
	 * Lista as notas de uma venda.
	 *
	 * @param sourceType      origem
	 * @param sourceReference identificador da origem
	 * @return notas da venda
	 */
	@Override
	public List<FiscalInvoice> findBySource(FiscalInvoiceSource sourceType, String sourceReference) {
		return repository.findBySourceTypeAndSourceReferenceOrderByCreatedAtDesc(sourceType.name(), sourceReference)
				.stream().map(this::toDomain).toList();
	}

	/**
	 * Lista notas paginadas, mais recentes primeiro.
	 *
	 * @param status   situação (nulo = todas)
	 * @param pageable paginação
	 * @return página de notas
	 */
	@Override
	public Page<FiscalInvoice> search(FiscalInvoiceStatus status, Pageable pageable) {
		Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
				Sort.by(Sort.Direction.DESC, "createdAt"));
		Page<FiscalInvoiceEntity> page = status == null ? repository.findAll(sorted)
				: repository.findByStatus(status.name(), sorted);
		return page.map(this::toDomain);
	}

	/**
	 * Corta textos ao tamanho da coluna.
	 *
	 * @param value     texto
	 * @param maxLength tamanho máximo
	 * @return texto cortado ou nulo
	 */
	private String truncate(String value, int maxLength) {
		if (value == null || value.length() <= maxLength) {
			return value;
		}
		return value.substring(0, maxLength);
	}

	/**
	 * Converte a entidade em modelo de domínio.
	 *
	 * @param entity entidade
	 * @return nota de domínio
	 */
	private FiscalInvoice toDomain(FiscalInvoiceEntity entity) {
		return new FiscalInvoice(entity.getInvoiceId(), FiscalInvoiceSource.valueOf(entity.getSourceType()),
				entity.getOrderId(), entity.getManualSaleId(), entity.getSourceReference(),
				FiscalEnvironment.valueOf(entity.getEnvironment()), entity.getInvoiceSeries(),
				entity.getInvoiceNumber(), entity.getAccessKey(), entity.getProtocolNumber(),
				FiscalInvoiceStatus.valueOf(entity.getStatus()), entity.getStatusCode(), entity.getStatusMessage(),
				entity.getRecipientName(), entity.getRecipientDocument(), entity.getTotalAmount(),
				entity.getAuthorizedXml(), entity.getIssuedAt(), entity.getCanceledAt(), entity.getCancelReason(),
				entity.getCreatedBy(), entity.getCreatedAt(), entity.getUpdatedAt());
	}
}
