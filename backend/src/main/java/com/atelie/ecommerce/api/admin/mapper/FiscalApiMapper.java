package com.atelie.ecommerce.api.admin.mapper;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.dto.fiscal.FiscalAddressPayload;
import com.atelie.ecommerce.application.dto.fiscal.FiscalInvoiceResponse;
import com.atelie.ecommerce.application.dto.fiscal.FiscalSettingsRequest;
import com.atelie.ecommerce.application.dto.fiscal.FiscalSettingsResponse;
import com.atelie.ecommerce.application.dto.fiscal.InvoiceDraftPayload;
import com.atelie.ecommerce.application.dto.fiscal.InvoiceItemPayload;
import com.atelie.ecommerce.application.dto.fiscal.InvoicePreparationResponse;
import com.atelie.ecommerce.application.dto.fiscal.InvoiceRecipientPayload;
import com.atelie.ecommerce.application.dto.fiscal.MissingFiscalFieldResponse;
import com.atelie.ecommerce.application.service.fiscal.InvoicePreparation;
import com.atelie.ecommerce.domain.fiscal.model.FiscalEnvironment;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoice;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceSource;
import com.atelie.ecommerce.domain.fiscal.model.FiscalSettings;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceAddress;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceDraft;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceItem;
import com.atelie.ecommerce.domain.fiscal.model.InvoicePaymentMethod;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceRecipient;
import com.atelie.ecommerce.domain.fiscal.model.MissingFiscalField;

/**
 * Converte os dados da NF-e entre o formato da API e o modelo de domínio.
 */
@Component
public class FiscalApiMapper {

	/**
	 * Converte a configuração em resposta, com as pendências para emitir.
	 *
	 * @param settings configuração
	 * @param missing  pendências
	 * @return resposta da API
	 */
	public FiscalSettingsResponse toResponse(FiscalSettings settings, List<MissingFiscalField> missing) {
		return new FiscalSettingsResponse(settings.automaticEmission(), settings.environment().name(),
				settings.invoiceSeries(), settings.nextInvoiceNumber(), settings.legalName(), settings.tradeName(),
				settings.companyDocument(), settings.stateRegistration(), toAddressPayload(settings.address()),
				settings.phone(), settings.defaultNcm(), settings.operationNature(), settings.additionalInfo(),
				settings.certificateConfigured(), settings.certificateHolder(),
				isoText(settings.certificateExpiresAt()), missing.isEmpty(), toMissing(missing));
	}

	/**
	 * Converte o pedido de configuração em modelo (dados do certificado não vêm da
	 * API).
	 *
	 * @param request pedido
	 * @return configuração desejada
	 */
	public FiscalSettings toDomain(FiscalSettingsRequest request) {
		return new FiscalSettings(null, request.automaticEmission(), FiscalEnvironment.valueOf(request.environment()),
				request.invoiceSeries(), request.nextInvoiceNumber(), request.legalName(), request.tradeName(),
				request.companyDocument(), request.stateRegistration(), toDomainAddress(request.address()), request.phone(),
				request.defaultNcm(), request.operationNature(), request.additionalInfo(), false, null, null, null);
	}

	/**
	 * Converte o rascunho enviado pelo admin em modelo.
	 *
	 * @param payload rascunho da API
	 * @return rascunho de domínio
	 */
	public InvoiceDraft toDomain(InvoiceDraftPayload payload) {
		InvoiceRecipientPayload recipient = payload.recipient();
		InvoiceRecipient domainRecipient = recipient == null ? null
				: new InvoiceRecipient(recipient.name(), recipient.document(), recipient.email(), recipient.phone(),
						toDomainAddress(recipient.address()));
		List<InvoiceItem> items = payload.items() == null ? List.of()
				: payload.items().stream()
						.map(item -> new InvoiceItem(item.variantId(), item.code(), item.description(), item.gtin(),
								item.ncmCode(), item.quantity(), item.unitPrice()))
						.toList();
		return new InvoiceDraft(FiscalInvoiceSource.valueOf(payload.sourceType()), payload.sourceId(),
				payload.sourceLabel(), domainRecipient, items, payload.shippingAmount(), payload.discountAmount(),
				payload.paymentMethod() == null ? null : InvoicePaymentMethod.valueOf(payload.paymentMethod()),
				payload.inPerson(), payload.additionalInfo());
	}

	/**
	 * Converte o rascunho de domínio em formato da API.
	 *
	 * @param draft rascunho
	 * @return rascunho da API
	 */
	public InvoiceDraftPayload toPayload(InvoiceDraft draft) {
		InvoiceRecipient recipient = draft.recipient();
		InvoiceRecipientPayload recipientPayload = recipient == null ? null
				: new InvoiceRecipientPayload(recipient.name(), recipient.document(), recipient.email(),
						recipient.phone(), toAddressPayload(recipient.address()));
		List<InvoiceItemPayload> items = draft.items() == null ? List.of()
				: draft.items().stream()
						.map(item -> new InvoiceItemPayload(item.variantId(), item.code(), item.description(),
								item.gtin(), item.ncmCode(), item.quantity(), item.unitPrice()))
						.toList();
		return new InvoiceDraftPayload(draft.sourceType().name(), draft.sourceId(), draft.sourceLabel(),
				recipientPayload, items, draft.shippingAmount(), draft.discountAmount(),
				draft.paymentMethod() == null ? null : draft.paymentMethod().name(), draft.inPerson(),
				draft.additionalInfo());
	}

	/**
	 * Converte a preparação da nota em resposta.
	 *
	 * @param preparation preparação
	 * @return resposta da API
	 */
	public InvoicePreparationResponse toResponse(InvoicePreparation preparation) {
		return new InvoicePreparationResponse(toPayload(preparation.draft()), toMissing(preparation.missingFields()),
				toMissing(preparation.settingsMissing()),
				preparation.existingInvoices().stream().map(this::toResponse).toList());
	}

	/**
	 * Converte a nota em resposta.
	 *
	 * @param invoice nota
	 * @return resposta da API
	 */
	public FiscalInvoiceResponse toResponse(FiscalInvoice invoice) {
		String sourceId = invoice.orderId() != null ? invoice.orderId().toString()
				: invoice.manualSaleId() != null ? invoice.manualSaleId().toString() : invoice.sourceReference();
		return new FiscalInvoiceResponse(invoice.id().toString(), invoice.sourceType().name(), sourceId,
				invoice.draft() == null ? null : invoice.draft().sourceLabel(), invoice.environment().name(),
				invoice.invoiceSeries(), invoice.invoiceNumber(), invoice.accessKey(), invoice.protocolNumber(),
				invoice.status().name(), invoice.statusCode(), invoice.statusMessage(), invoice.recipientName(),
				invoice.recipientDocument(), invoice.totalAmount(), isoText(invoice.issuedAt()),
				isoText(invoice.canceledAt()), invoice.cancelReason(), invoice.createdBy(), invoice.canRetry());
	}

	/**
	 * Converte pendências em resposta.
	 *
	 * @param missing pendências
	 * @return lista da API
	 */
	private List<MissingFiscalFieldResponse> toMissing(List<MissingFiscalField> missing) {
		return missing.stream().map(item -> new MissingFiscalFieldResponse(item.field(), item.message())).toList();
	}

	/**
	 * Converte endereço de domínio para a API.
	 *
	 * @param address endereço
	 * @return endereço da API
	 */
	private FiscalAddressPayload toAddressPayload(InvoiceAddress address) {
		if (address == null) {
			return null;
		}
		return new FiscalAddressPayload(address.street(), address.streetNumber(), address.complement(),
				address.district(), address.cityName(), address.cityIbgeCode(), address.stateCode(),
				address.zipCode());
	}

	/**
	 * Converte endereço da API para o domínio.
	 *
	 * @param payload endereço da API
	 * @return endereço de domínio
	 */
	private InvoiceAddress toDomainAddress(FiscalAddressPayload payload) {
		if (payload == null) {
			return new InvoiceAddress(null, null, null, null, null, null, null, null);
		}
		return new InvoiceAddress(payload.street(), payload.streetNumber(), payload.complement(), payload.district(),
				payload.cityName(), payload.cityIbgeCode(), payload.stateCode(), payload.zipCode());
	}

	/**
	 * Formata data/hora em ISO-8601.
	 *
	 * @param value data/hora
	 * @return texto ou nulo
	 */
	private static String isoText(OffsetDateTime value) {
		return value == null ? null : value.toString();
	}
}
