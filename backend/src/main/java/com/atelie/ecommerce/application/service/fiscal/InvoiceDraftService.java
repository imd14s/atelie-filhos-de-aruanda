package com.atelie.ecommerce.application.service.fiscal;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.finance.gateway.ManualSaleGateway;
import com.atelie.ecommerce.domain.finance.model.ManualSale;
import com.atelie.ecommerce.domain.fiscal.gateway.CityCodeLookup;
import com.atelie.ecommerce.domain.fiscal.gateway.FiscalInvoiceGateway;
import com.atelie.ecommerce.domain.fiscal.gateway.FiscalSettingsGateway;
import com.atelie.ecommerce.domain.fiscal.gateway.VariantFiscalGateway;
import com.atelie.ecommerce.domain.fiscal.gateway.VariantFiscalGateway.VariantFiscalData;
import com.atelie.ecommerce.domain.fiscal.model.FiscalDataValidator;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoice;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceSource;
import com.atelie.ecommerce.domain.fiscal.model.FiscalSettings;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceAddress;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceDraft;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceItem;
import com.atelie.ecommerce.domain.fiscal.model.InvoicePaymentMethod;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceRecipient;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;

/**
 * Prepara o rascunho da NF-e a partir de um pedido online ou de uma venda
 * manual, completando automaticamente o que for possível (código IBGE pelo CEP,
 * NCM lembrado do produto ou padrão da loja) e apontando o que o admin ainda
 * precisa preencher.
 */
@Service
public class InvoiceDraftService {

	private final OrderRepository orderRepository;
	private final ManualSaleGateway manualSaleGateway;
	private final FiscalSettingsGateway settingsGateway;
	private final FiscalInvoiceGateway invoiceGateway;
	private final VariantFiscalGateway variantFiscalGateway;
	private final CityCodeLookup cityCodeLookup;

	/**
	 * Cria o serviço.
	 *
	 * @param orderRepository      pedidos
	 * @param manualSaleGateway    vendas manuais
	 * @param settingsGateway      configuração fiscal
	 * @param invoiceGateway       notas emitidas
	 * @param variantFiscalGateway dados fiscais das variantes
	 * @param cityCodeLookup       consulta de código IBGE por CEP
	 */
	public InvoiceDraftService(OrderRepository orderRepository, ManualSaleGateway manualSaleGateway,
			FiscalSettingsGateway settingsGateway, FiscalInvoiceGateway invoiceGateway,
			VariantFiscalGateway variantFiscalGateway, CityCodeLookup cityCodeLookup) {
		this.orderRepository = orderRepository;
		this.manualSaleGateway = manualSaleGateway;
		this.settingsGateway = settingsGateway;
		this.invoiceGateway = invoiceGateway;
		this.variantFiscalGateway = variantFiscalGateway;
		this.cityCodeLookup = cityCodeLookup;
	}

	/**
	 * Prepara a nota de um pedido online.
	 *
	 * @param orderId pedido
	 * @return rascunho, pendências e notas existentes
	 */
	public InvoicePreparation prepareForOrder(UUID orderId) {
		Order order = orderRepository.findById(orderId.toString())
				.orElseThrow(() -> new NotFoundException("Pedido não encontrado."));
		List<FiscalInvoice> existing = invoiceGateway.findBySource(FiscalInvoiceSource.ORDER, orderId.toString());
		InvoiceDraft draft = lastRetryableDraft(existing).orElseGet(() -> draftFromOrder(orderId, order));
		return prepare(draft, existing);
	}

	/**
	 * Prepara a nota de uma venda manual.
	 *
	 * @param saleId venda manual
	 * @return rascunho, pendências e notas existentes
	 */
	public InvoicePreparation prepareForManualSale(UUID saleId) {
		ManualSale sale = manualSaleGateway.findById(saleId)
				.orElseThrow(() -> new NotFoundException("Venda não encontrada."));
		List<FiscalInvoice> existing = invoiceGateway.findBySource(FiscalInvoiceSource.MANUAL_SALE,
				saleId.toString());
		InvoiceDraft draft = lastRetryableDraft(existing).orElseGet(() -> draftFromManualSale(sale));
		return prepare(draft, existing);
	}

	/**
	 * Completa automaticamente um rascunho: normaliza documentos, busca o código
	 * IBGE pelo CEP e aplica o NCM lembrado/padrão nos itens sem NCM.
	 *
	 * @param draft rascunho informado
	 * @return rascunho completado
	 */
	public InvoiceDraft complete(InvoiceDraft draft) {
		FiscalSettings settings = settingsGateway.findCurrent().orElseGet(FiscalSettings::defaults);
		InvoiceRecipient recipient = draft.recipient();
		if (recipient != null) {
			InvoiceAddress address = completeAddress(recipient.address());
			recipient = new InvoiceRecipient(recipient.name() == null ? null : recipient.name().trim(),
					FiscalDataValidator.digitsOnly(recipient.document()), recipient.email(), recipient.phone(),
					address);
		}
		List<InvoiceItem> items = completeItems(draft.items(), settings.defaultNcm());
		return new InvoiceDraft(draft.sourceType(), draft.sourceId(), draft.sourceLabel(), recipient, items,
				draft.shippingAmount(), draft.discountAmount(), draft.paymentMethod(), draft.inPerson(),
				draft.additionalInfo());
	}

	/**
	 * Monta a preparação final (rascunho completado + pendências).
	 *
	 * @param draft    rascunho base
	 * @param existing notas existentes
	 * @return preparação
	 */
	private InvoicePreparation prepare(InvoiceDraft draft, List<FiscalInvoice> existing) {
		InvoiceDraft completed = complete(draft);
		FiscalSettings settings = settingsGateway.findCurrent().orElseGet(FiscalSettings::defaults);
		return new InvoicePreparation(completed, FiscalDataValidator.validateDraft(completed),
				FiscalDataValidator.validateSettings(settings, OffsetDateTime.now(ZoneOffset.UTC)), existing);
	}

	/**
	 * Reaproveita os dados da última tentativa rejeitada ou com falha, para que o
	 * admin não precise redigitar.
	 *
	 * @param existing notas existentes (mais recentes primeiro)
	 * @return rascunho da última tentativa, se houver
	 */
	private Optional<InvoiceDraft> lastRetryableDraft(List<FiscalInvoice> existing) {
		return existing.stream().filter(FiscalInvoice::canRetry).map(FiscalInvoice::draft).filter(Objects::nonNull)
				.findFirst();
	}

	/**
	 * Monta o rascunho a partir do pedido online.
	 *
	 * @param orderId pedido
	 * @param order   dados do pedido
	 * @return rascunho
	 */
	private InvoiceDraft draftFromOrder(UUID orderId, Order order) {
		InvoiceAddress address = new InvoiceAddress(order.getShippingStreet(), order.getShippingNumber(),
				order.getShippingComplement(), order.getShippingNeighborhood(), order.getShippingCity(), null,
				order.getShippingState(), FiscalDataValidator.digitsOnly(order.getShippingZipCode()));
		InvoiceRecipient recipient = new InvoiceRecipient(order.getCustomerName(), order.getCustomerDocument(),
				order.getCustomerEmail(), order.getCustomerPhone(), address);
		List<OrderItem> orderItems = order.getItems() == null ? List.of() : order.getItems();
		Map<UUID, VariantFiscalData> fiscalData = variantFiscalGateway
				.findByVariantIds(orderItems.stream().map(item -> parseUuid(item.getVariantId()))
						.filter(Objects::nonNull).toList());
		List<InvoiceItem> items = new ArrayList<>();
		for (OrderItem orderItem : orderItems) {
			UUID variantId = parseUuid(orderItem.getVariantId());
			VariantFiscalData data = variantId == null ? null : fiscalData.get(variantId);
			items.add(new InvoiceItem(variantId, firstFilled(orderItem.getSku(), orderItem.getProductId()),
					describeOrderItem(orderItem), data == null ? null : data.gtin(),
					data == null ? null : data.ncmCode(),
					orderItem.getQuantity() == null ? null : BigDecimal.valueOf(orderItem.getQuantity()),
					orderItem.getPrice()));
		}
		String label = "Pedido " + (order.getOrderNumber() == null ? orderId : "#" + order.getOrderNumber());
		return new InvoiceDraft(FiscalInvoiceSource.ORDER, orderId, label, recipient, items, order.getShippingCost(),
				order.getDiscount(), InvoicePaymentMethod.fromOrderPayment(order.getPaymentMethod()), false, label);
	}

	/**
	 * Monta o rascunho a partir da venda manual (o cliente é preenchido pelo
	 * admin).
	 *
	 * @param sale venda manual
	 * @return rascunho
	 */
	private InvoiceDraft draftFromManualSale(ManualSale sale) {
		VariantFiscalData data = sale.variantId() == null ? null
				: variantFiscalGateway.findByVariantIds(List.of(sale.variantId())).get(sale.variantId());
		String description = sale.variantLabel() == null || sale.variantLabel().isBlank() ? sale.productTitle()
				: sale.productTitle() + " - " + sale.variantLabel();
		InvoiceItem item = new InvoiceItem(sale.variantId(), firstFilled(sale.productSku(), "AVULSO"), description,
				data == null ? null : data.gtin(), data == null ? null : data.ncmCode(),
				sale.quantity() == null ? null : BigDecimal.valueOf(sale.quantity()), sale.unitPrice());
		InvoiceRecipient recipient = new InvoiceRecipient(null, null, null, null,
				new InvoiceAddress(null, null, null, null, null, null, null, null));
		String label = "Venda manual - " + sale.productTitle();
		return new InvoiceDraft(FiscalInvoiceSource.MANUAL_SALE, sale.id(), label, recipient, List.of(item),
				BigDecimal.ZERO, BigDecimal.ZERO, null, true, null);
	}

	/**
	 * Completa o código IBGE do endereço pelo CEP.
	 *
	 * @param address endereço informado
	 * @return endereço completado
	 */
	private InvoiceAddress completeAddress(InvoiceAddress address) {
		if (address == null) {
			return new InvoiceAddress(null, null, null, null, null, null, null, null);
		}
		String zipCode = FiscalDataValidator.digitsOnly(address.zipCode());
		String ibgeCode = FiscalDataValidator.digitsOnly(address.cityIbgeCode());
		if (ibgeCode.length() != 7 && zipCode.length() == 8) {
			ibgeCode = cityCodeLookup.findIbgeCodeByZipCode(zipCode).orElse(null);
		}
		return new InvoiceAddress(address.street(), address.streetNumber(), address.complement(), address.district(),
				address.cityName(), ibgeCode == null || ibgeCode.isEmpty() ? null : ibgeCode,
				address.stateCode() == null ? null : address.stateCode().trim().toUpperCase(java.util.Locale.ROOT),
				zipCode.isEmpty() ? null : zipCode);
	}

	/**
	 * Aplica o NCM padrão da loja nos itens sem NCM.
	 *
	 * @param items      itens
	 * @param defaultNcm NCM padrão (pode ser nulo)
	 * @return itens completados
	 */
	private List<InvoiceItem> completeItems(List<InvoiceItem> items, String defaultNcm) {
		if (items == null) {
			return List.of();
		}
		return items.stream().map(item -> {
			String ncmCode = FiscalDataValidator.digitsOnly(item.ncmCode());
			if (ncmCode.length() != 8 && defaultNcm != null) {
				ncmCode = defaultNcm;
			}
			return new InvoiceItem(item.variantId(), item.code(), item.description(), item.gtin(),
					ncmCode.isEmpty() ? null : ncmCode, item.quantity(), item.unitPrice());
		}).toList();
	}

	/**
	 * Monta a descrição do item com cor e tamanho.
	 *
	 * @param item item do pedido
	 * @return descrição
	 */
	private static String describeOrderItem(OrderItem item) {
		StringBuilder description = new StringBuilder(item.getProductTitle() == null ? "" : item.getProductTitle());
		if (item.getColor() != null && !item.getColor().isBlank()) {
			description.append(" - ").append(item.getColor());
		}
		if (item.getSize() != null && !item.getSize().isBlank()) {
			description.append(" - ").append(item.getSize());
		}
		return description.toString();
	}

	/**
	 * Converte texto em UUID sem lançar exceção.
	 *
	 * @param value texto
	 * @return UUID ou nulo
	 */
	private static UUID parseUuid(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			return UUID.fromString(value);
		} catch (IllegalArgumentException exception) {
			return null;
		}
	}

	/**
	 * Devolve o primeiro valor preenchido.
	 *
	 * @param first    primeiro valor
	 * @param fallback alternativa
	 * @return valor preenchido
	 */
	private static String firstFilled(String first, String fallback) {
		return first == null || first.isBlank() ? fallback : first;
	}

}
