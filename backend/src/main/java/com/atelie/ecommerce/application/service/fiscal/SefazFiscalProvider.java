package com.atelie.ecommerce.application.service.fiscal;

import java.util.UUID;
import java.util.concurrent.Executor;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.atelie.ecommerce.domain.fiscal.model.FiscalProvider;

/**
 * Provedor fiscal da emissão automática direto na Sefaz.
 *
 * <p>
 * A chamada acontece dentro da aprovação do pagamento; por isso este provedor
 * apenas agenda a emissão para depois que a transação do pagamento for gravada,
 * em outra thread. Lentidão ou falha da Sefaz nunca desfaz o pagamento.
 * </p>
 */
@Component
public class SefazFiscalProvider implements FiscalProvider {

	/** Referência devolvida quando a emissão é agendada. */
	public static final String SCHEDULED = "AGENDADA";

	private final AutomaticInvoiceJob automaticInvoiceJob;
	private final Executor taskExecutor;

	/**
	 * Cria o provedor.
	 *
	 * @param automaticInvoiceJob job de emissão automática
	 * @param taskExecutor        executor assíncrono da aplicação
	 */
	public SefazFiscalProvider(AutomaticInvoiceJob automaticInvoiceJob,
			@Qualifier("taskExecutor") Executor taskExecutor) {
		this.automaticInvoiceJob = automaticInvoiceJob;
		this.taskExecutor = taskExecutor;
	}

	/**
	 * Nome do provedor exibido nos logs.
	 *
	 * @return "Sefaz"
	 */
	@Override
	public String getProviderName() {
		return "Sefaz";
	}

	/**
	 * Agenda a emissão da NF-e do pedido para depois do commit da transação atual.
	 *
	 * @param orderId pedido pago
	 * @return {@link #SCHEDULED}
	 */
	@Override
	public String emitInvoice(UUID orderId) {
		Runnable task = () -> automaticInvoiceJob.emitForOrder(orderId);
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				/**
				 * Dispara a emissão somente se o pagamento foi gravado.
				 */
				@Override
				public void afterCommit() {
					taskExecutor.execute(task);
				}
			});
		} else {
			taskExecutor.execute(task);
		}
		return SCHEDULED;
	}

	/**
	 * Devolve o endereço do DANFE de uma nota.
	 *
	 * @param externalReference identificador da nota
	 * @return caminho do DANFE na API administrativa
	 */
	@Override
	public String getInvoicePdfUrl(String externalReference) {
		return String.format(InvoiceEmissionService.DANFE_PATH, externalReference);
	}
}
