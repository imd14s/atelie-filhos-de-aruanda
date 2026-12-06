import { useCallback, useEffect, useState } from 'react';
import { AlertTriangle, Ban, FileCode, FileText, Loader2, RefreshCcw } from 'lucide-react';
import BaseModal from '../ui/BaseModal';
import Button from '../ui/Button';
import { FiscalFormField, FISCAL_INPUT_CLASSES } from './FiscalFormField';
import { InvoiceEmissionModal } from './InvoiceEmissionModal';
import { FiscalService, fiscalErrorMessage } from '../../services/FiscalService';
import { useToast } from '../../context/ToastContext';
import { formatCurrency } from '../../utils/currency';
import { formatDateTime, formatDocument, INVOICE_STATUS_CLASSES, INVOICE_STATUS_LABELS } from '../../utils/fiscalFormat';
import type { FiscalInvoice, FiscalInvoiceStatus } from '../../types/fiscal';

const STATUS_FILTERS: Array<{ value: FiscalInvoiceStatus | ''; label: string }> = [
  { value: '', label: 'Todas' },
  { value: 'AUTHORIZED', label: 'Autorizadas' },
  { value: 'REJECTED', label: 'Rejeitadas' },
  { value: 'FAILED', label: 'Falha no envio' },
  { value: 'CANCELED', label: 'Canceladas' }
];

const MIN_REASON = 15;

/**
 * Lista das notas emitidas com ações: abrir DANFE, baixar XML, cancelar e corrigir/reenviar.
 *
 * @returns seção com a lista de notas
 */
export function FiscalInvoiceList() {
  const { addToast } = useToast();
  const [invoices, setInvoices] = useState<FiscalInvoice[]>([]);
  const [page, setPage] = useState(0);
  const [isLastPage, setIsLastPage] = useState(true);
  const [statusFilter, setStatusFilter] = useState<FiscalInvoiceStatus | ''>('');
  const [loading, setLoading] = useState(false);
  const [loadError, setLoadError] = useState('');
  const [cancelTarget, setCancelTarget] = useState<FiscalInvoice | null>(null);
  const [cancelReason, setCancelReason] = useState('');
  const [cancelError, setCancelError] = useState('');
  const [canceling, setCanceling] = useState(false);
  const [retryTarget, setRetryTarget] = useState<FiscalInvoice | null>(null);

  const loadPage = useCallback(
    async (pageNumber: number) => {
      setLoading(true);
      setLoadError('');
      try {
        const result = await FiscalService.listInvoices(pageNumber, statusFilter || undefined);
        setInvoices((previous) => (pageNumber === 0 ? result.content : [...previous, ...result.content]));
        setPage(result.number);
        setIsLastPage(result.last);
      } catch (error) {
        setLoadError(fiscalErrorMessage(error, 'Não foi possível carregar as notas.'));
      } finally {
        setLoading(false);
      }
    },
    [statusFilter]
  );

  useEffect(() => {
    loadPage(0);
  }, [loadPage]);

  const runDownload = async (action: () => Promise<void>, failure: string) => {
    try {
      await action();
    } catch (error) {
      addToast(fiscalErrorMessage(error, failure), 'error');
    }
  };

  const handleCancel = async () => {
    if (!cancelTarget) return;
    const reason = cancelReason.trim();
    if (reason.length < MIN_REASON) {
      setCancelError(`Escreva o motivo com pelo menos ${MIN_REASON} caracteres.`);
      return;
    }
    setCanceling(true);
    setCancelError('');
    try {
      await FiscalService.cancel(cancelTarget.id, reason);
      addToast(`NF-e nº ${cancelTarget.invoiceNumber} cancelada.`, 'success');
      setCancelTarget(null);
      setCancelReason('');
      loadPage(0);
    } catch (error) {
      setCancelError(fiscalErrorMessage(error, 'A nota não foi cancelada. Tente novamente.'));
    } finally {
      setCanceling(false);
    }
  };

  return (
    <section className="rounded-xl border border-gray-200 bg-white p-4 shadow-sm sm:p-6" aria-labelledby="fiscal-invoices-title">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <h2 id="fiscal-invoices-title" className="text-lg font-bold text-gray-900">
          Notas emitidas
        </h2>
        <label className="flex items-center gap-2 text-sm text-gray-700">
          <span className="shrink-0">Mostrar</span>
          <select
            className={`${FISCAL_INPUT_CLASSES} sm:w-48`}
            value={statusFilter}
            onChange={(event) => setStatusFilter(event.target.value as FiscalInvoiceStatus | '')}
          >
            {STATUS_FILTERS.map((filter) => (
              <option key={filter.value || 'all'} value={filter.value}>
                {filter.label}
              </option>
            ))}
          </select>
        </label>
      </div>

      {loadError && (
        <div role="alert" className="mt-4 flex flex-col gap-2 rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-800 sm:flex-row sm:items-center sm:justify-between">
          <span className="flex items-start gap-2">
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
            {loadError}
          </span>
          <Button type="button" variant="secondary" size="sm" className="min-h-[44px]" onClick={() => loadPage(0)}>
            Tentar novamente
          </Button>
        </div>
      )}

      {!loading && !loadError && invoices.length === 0 && (
        <div className="mt-4 rounded-lg border border-dashed border-gray-300 p-6 text-center text-sm text-gray-600">
          <FileText className="mx-auto mb-2 h-8 w-8 text-gray-400" aria-hidden="true" />
          Nenhuma nota por aqui ainda. Emita pelo detalhe de um pedido pago ou pela lista de vendas manuais no Financeiro.
        </div>
      )}

      <ul className="mt-4 space-y-3">
        {invoices.map((invoice) => (
          <li key={invoice.id} className="rounded-lg border border-gray-200 p-3 sm:p-4">
            <div className="flex flex-wrap items-start justify-between gap-2">
              <div className="min-w-0">
                <p className="font-semibold text-gray-900">
                  NF-e nº {invoice.invoiceNumber} <span className="font-normal text-gray-500">· série {invoice.invoiceSeries}</span>
                </p>
                <p className="break-words text-sm text-gray-600">{invoice.sourceLabel ?? (invoice.sourceType === 'ORDER' ? 'Pedido' : 'Venda manual')}</p>
              </div>
              <span className={`rounded-full border px-2.5 py-1 text-xs font-semibold ${INVOICE_STATUS_CLASSES[invoice.status]}`}>
                {INVOICE_STATUS_LABELS[invoice.status]}
                {invoice.environment === 'HOMOLOGATION' ? ' · teste' : ''}
              </span>
            </div>
            <dl className="mt-2 grid grid-cols-1 gap-x-4 gap-y-1 text-sm text-gray-700 sm:grid-cols-3">
              <div>
                <dt className="sr-only">Cliente</dt>
                <dd className="break-words">
                  {invoice.recipientName ?? '—'} {invoice.recipientDocument ? `(${formatDocument(invoice.recipientDocument)})` : ''}
                </dd>
              </div>
              <div>
                <dt className="sr-only">Valor</dt>
                <dd>{formatCurrency(invoice.totalAmount)}</dd>
              </div>
              <div>
                <dt className="sr-only">Emissão</dt>
                <dd>{formatDateTime(invoice.issuedAt)}</dd>
              </div>
            </dl>
            {invoice.status !== 'AUTHORIZED' && invoice.statusMessage && (
              <p className="mt-2 break-words text-sm text-gray-700">
                {invoice.statusCode ? `Sefaz ${invoice.statusCode}: ` : ''}
                {invoice.statusMessage}
              </p>
            )}
            {invoice.status === 'CANCELED' && invoice.cancelReason && (
              <p className="mt-2 break-words text-sm text-gray-700">Motivo do cancelamento: {invoice.cancelReason}</p>
            )}
            <div className="mt-3 flex flex-wrap gap-2">
              {(invoice.status === 'AUTHORIZED' || invoice.status === 'CANCELED') && invoice.accessKey && (
                <>
                  <Button
                    type="button"
                    variant="secondary"
                    size="sm"
                    className="min-h-[44px] flex-1 sm:flex-none"
                    onClick={() => runDownload(() => FiscalService.openDanfe(invoice.id), 'Não foi possível abrir o DANFE.')}
                  >
                    <FileText className="h-4 w-4" aria-hidden="true" />
                    DANFE
                  </Button>
                  <Button
                    type="button"
                    variant="secondary"
                    size="sm"
                    className="min-h-[44px] flex-1 sm:flex-none"
                    onClick={() => runDownload(() => FiscalService.downloadXml(invoice), 'Não foi possível baixar o XML.')}
                  >
                    <FileCode className="h-4 w-4" aria-hidden="true" />
                    XML
                  </Button>
                </>
              )}
              {invoice.status === 'AUTHORIZED' && (
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  className="min-h-[44px] flex-1 text-red-700 hover:bg-red-50 sm:flex-none"
                  onClick={() => {
                    setCancelTarget(invoice);
                    setCancelReason('');
                    setCancelError('');
                  }}
                >
                  <Ban className="h-4 w-4" aria-hidden="true" />
                  Cancelar nota
                </Button>
              )}
              {invoice.canRetry && (
                <Button type="button" size="sm" className="min-h-[44px] flex-1 sm:flex-none" onClick={() => setRetryTarget(invoice)}>
                  <RefreshCcw className="h-4 w-4" aria-hidden="true" />
                  Corrigir e reenviar
                </Button>
              )}
            </div>
          </li>
        ))}
      </ul>

      {loading && (
        <div className="mt-4 flex items-center justify-center gap-2 text-sm text-gray-600" aria-busy="true">
          <Loader2 className="h-4 w-4 animate-spin" aria-hidden="true" />
          Carregando notas...
        </div>
      )}
      {!loading && !isLastPage && (
        <div className="mt-4 flex justify-center">
          <Button type="button" variant="secondary" className="min-h-[44px]" onClick={() => loadPage(page + 1)}>
            Carregar mais
          </Button>
        </div>
      )}

      <BaseModal isOpen={cancelTarget !== null} onClose={() => setCancelTarget(null)} title="Cancelar nota fiscal">
        {cancelTarget && (
          <form
            className="space-y-4"
            noValidate
            onSubmit={(event) => {
              event.preventDefault();
              handleCancel();
            }}
          >
            <p className="text-sm text-gray-700">
              O cancelamento da NF-e nº {cancelTarget.invoiceNumber} é enviado à Sefaz e não pode ser desfeito. A Sefaz só
              aceita cancelar dentro do prazo legal após a autorização.
            </p>
            <FiscalFormField
              id="fiscal-cancel-reason"
              label="Motivo do cancelamento"
              error={cancelError}
              hint={`${cancelReason.trim().length}/255 caracteres (mínimo ${MIN_REASON}).`}
            >
              <textarea
                className={`${FISCAL_INPUT_CLASSES} min-h-[96px]`}
                value={cancelReason}
                maxLength={255}
                onChange={(event) => setCancelReason(event.target.value)}
              />
            </FiscalFormField>
            <div className="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
              <Button type="button" variant="secondary" className="min-h-[44px]" onClick={() => setCancelTarget(null)}>
                Voltar
              </Button>
              <Button type="submit" variant="danger" className="min-h-[44px]" isLoading={canceling} aria-busy={canceling}>
                Confirmar cancelamento
              </Button>
            </div>
          </form>
        )}
      </BaseModal>

      {retryTarget && (
        <InvoiceEmissionModal
          isOpen
          sourceType={retryTarget.sourceType}
          sourceId={retryTarget.sourceId}
          onClose={() => {
            setRetryTarget(null);
            loadPage(0);
          }}
        />
      )}
    </section>
  );
}
