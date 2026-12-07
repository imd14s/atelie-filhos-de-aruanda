import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertTriangle, CheckCircle2, FileText, Loader2, Pencil, RefreshCcw, Settings } from 'lucide-react';
import BaseModal from '../ui/BaseModal';
import Button from '../ui/Button';
import { FiscalFormField, FISCAL_INPUT_CLASSES } from './FiscalFormField';
import { FiscalService, fiscalErrorMessage } from '../../services/FiscalService';
import { lookupZipCode } from '../../utils/zipCode';
import { formatCurrency } from '../../utils/currency';
import {
  digitsOnly,
  formatDocument,
  INVOICE_STATUS_LABELS,
  PAYMENT_METHOD_LABELS,
  STATE_CODES
} from '../../utils/fiscalFormat';
import { validateInvoiceDraft } from '../../utils/fiscalValidation';
import type {
  FiscalAddress,
  FiscalInvoice,
  FiscalInvoiceSource,
  InvoiceDraft,
  InvoiceItem,
  InvoicePaymentMethod,
  InvoicePreparation,
  MissingFiscalField
} from '../../types/fiscal';

type SectionKey = 'recipient' | 'address' | 'items' | 'payment';

interface InvoiceEmissionModalProps {
  /** Controla a visibilidade. */
  isOpen: boolean;
  /** Fecha o modal. */
  onClose: () => void;
  /** Origem da venda. */
  sourceType: FiscalInvoiceSource;
  /** Pedido ou venda manual. */
  sourceId: string;
  /** Chamado quando a nota é autorizada. */
  onAuthorized?: (invoice: FiscalInvoice) => void;
}

/**
 * Converte as pendências do servidor num mapa por campo.
 *
 * @param missing pendências
 * @returns mensagens por campo
 */
const toErrorMap = (missing: MissingFiscalField[]): Record<string, string> =>
  missing.reduce<Record<string, string>>((accumulator, item) => {
    accumulator[item.field] = item.message;
    return accumulator;
  }, {});

/**
 * Indica a seção do formulário a que um campo pertence.
 *
 * @param field caminho do campo
 * @returns seção
 */
const sectionOf = (field: string): SectionKey => {
  if (field.startsWith('recipient.address')) return 'address';
  if (field.startsWith('recipient')) return 'recipient';
  if (field.startsWith('items')) return 'items';
  return 'payment';
};

/**
 * Formulário para emitir a NF-e de um pedido ou de uma venda manual. Os dados já conhecidos aparecem
 * resumidos; somente as seções com dados faltando abrem para preenchimento.
 *
 * @param props propriedades do modal
 * @returns modal de emissão
 */
export function InvoiceEmissionModal({ isOpen, onClose, sourceType, sourceId, onAuthorized }: InvoiceEmissionModalProps) {
  const [preparation, setPreparation] = useState<InvoicePreparation | null>(null);
  const [draft, setDraft] = useState<InvoiceDraft | null>(null);
  const [loading, setLoading] = useState(false);
  const [loadError, setLoadError] = useState('');
  const [submitError, setSubmitError] = useState('');
  const [submitted, setSubmitted] = useState(false);
  const [emitting, setEmitting] = useState(false);
  const [lookingUpZip, setLookingUpZip] = useState(false);
  const [result, setResult] = useState<FiscalInvoice | null>(null);
  const [openSections, setOpenSections] = useState<Set<SectionKey>>(new Set());

  const loadPreparation = useCallback(async () => {
    setLoading(true);
    setLoadError('');
    setResult(null);
    setSubmitted(false);
    setSubmitError('');
    try {
      const prepared = await FiscalService.prepare(sourceType, sourceId);
      setPreparation(prepared);
      setDraft(prepared.draft);
      setOpenSections(new Set(prepared.missingFields.map((item) => sectionOf(item.field))));
    } catch (error) {
      setLoadError(fiscalErrorMessage(error, 'Não foi possível carregar os dados da venda.'));
    } finally {
      setLoading(false);
    }
  }, [sourceType, sourceId]);

  useEffect(() => {
    if (isOpen) {
      loadPreparation();
    }
  }, [isOpen, loadPreparation]);

  const errors = useMemo<Record<string, string>>(() => {
    if (!draft || !preparation) return {};
    return submitted ? validateInvoiceDraft(draft) : toErrorMap(preparation.missingFields);
  }, [draft, preparation, submitted]);

  const liveInvoice = preparation?.existingInvoices.find(
    (invoice) => invoice.status === 'AUTHORIZED' || (invoice.status === 'PROCESSING' && !invoice.canRetry)
  );

  const productsTotal = (draft?.items ?? []).reduce(
    (total, item) => total + (item.quantity ?? 0) * (item.unitPrice ?? 0),
    0
  );
  const invoiceTotal = productsTotal + (draft?.shippingAmount ?? 0) - (draft?.discountAmount ?? 0);

  const openSection = (section: SectionKey) => setOpenSections((previous) => new Set(previous).add(section));
  const isOpenSection = (section: SectionKey) =>
    openSections.has(section) || Object.keys(errors).some((field) => sectionOf(field) === section);

  const updateRecipient = (field: 'name' | 'document' | 'email' | 'phone', value: string) =>
    setDraft((previous) => (previous ? { ...previous, recipient: { ...previous.recipient, [field]: value } } : previous));

  const updateAddress = (field: keyof FiscalAddress, value: string) =>
    setDraft((previous) =>
      previous
        ? {
            ...previous,
            recipient: { ...previous.recipient, address: { ...previous.recipient.address, [field]: value } }
          }
        : previous
    );

  const updateItem = (index: number, field: keyof InvoiceItem, value: string) =>
    setDraft((previous) =>
      previous
        ? { ...previous, items: previous.items.map((item, position) => (position === index ? { ...item, [field]: value } : item)) }
        : previous
    );

  const handleZipBlur = async () => {
    if (!draft) return;
    const zipCode = digitsOnly(draft.recipient.address.zipCode);
    if (zipCode.length !== 8) return;
    setLookingUpZip(true);
    const found = await lookupZipCode(zipCode);
    setLookingUpZip(false);
    if (!found) return;
    setDraft((previous) => {
      if (!previous) return previous;
      const current = previous.recipient.address;
      return {
        ...previous,
        recipient: {
          ...previous.recipient,
          address: {
            ...current,
            zipCode,
            street: current.street || found.street,
            district: current.district || found.district,
            cityName: found.cityName || current.cityName,
            stateCode: found.stateCode || current.stateCode,
            cityIbgeCode: found.cityIbgeCode || current.cityIbgeCode
          }
        }
      };
    });
  };

  const handleEmit = async () => {
    if (!draft) return;
    setSubmitted(true);
    setSubmitError('');
    const localErrors = validateInvoiceDraft(draft);
    if (Object.keys(localErrors).length > 0) {
      setOpenSections((previous) => {
        const next = new Set(previous);
        Object.keys(localErrors).forEach((field) => next.add(sectionOf(field)));
        return next;
      });
      setSubmitError('Complete os campos destacados para emitir a nota.');
      return;
    }
    setEmitting(true);
    try {
      const invoice = await FiscalService.emit(draft);
      setResult(invoice);
      if (invoice.status === 'AUTHORIZED') {
        onAuthorized?.(invoice);
      }
    } catch (error) {
      setSubmitError(fiscalErrorMessage(error, 'Não foi possível emitir a nota. Tente novamente.'));
    } finally {
      setEmitting(false);
    }
  };

  const handleOpenDanfe = async (invoiceId: string) => {
    try {
      await FiscalService.openDanfe(invoiceId);
    } catch (error) {
      setSubmitError(fiscalErrorMessage(error, 'Não foi possível abrir o DANFE.'));
    }
  };

  const renderSectionHeader = (section: SectionKey, title: string, summary: string) => (
    <div className="flex items-start justify-between gap-3">
      <div className="min-w-0">
        <h3 className="text-sm font-bold uppercase tracking-wide text-gray-700">{title}</h3>
        {!isOpenSection(section) && <p className="mt-1 break-words text-sm text-gray-600">{summary}</p>}
      </div>
      {!isOpenSection(section) && (
        <Button type="button" variant="ghost" size="sm" className="min-h-[44px] shrink-0" onClick={() => openSection(section)}>
          <Pencil className="h-4 w-4" aria-hidden="true" />
          Alterar
        </Button>
      )}
    </div>
  );

  const renderBody = () => {
    if (loading) {
      return (
        <div className="flex items-center justify-center gap-2 py-12 text-gray-600" aria-busy="true">
          <Loader2 className="h-5 w-5 animate-spin" aria-hidden="true" />
          Carregando dados da venda...
        </div>
      );
    }
    if (loadError) {
      return (
        <div role="alert" className="space-y-3 rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-800">
          <p className="flex items-start gap-2">
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
            {loadError}
          </p>
          <Button type="button" variant="secondary" className="min-h-[44px]" onClick={loadPreparation}>
            <RefreshCcw className="h-4 w-4" aria-hidden="true" />
            Tentar novamente
          </Button>
        </div>
      );
    }
    if (!preparation || !draft) {
      return null;
    }
    if (preparation.settingsMissing.length > 0) {
      return (
        <div role="alert" className="space-y-3 rounded-lg border border-amber-200 bg-amber-50 p-4 text-sm text-amber-900">
          <p className="flex items-start gap-2 font-semibold">
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
            A configuração da nota fiscal está incompleta.
          </p>
          <ul className="list-disc space-y-1 pl-6">
            {preparation.settingsMissing.map((item) => (
              <li key={item.field}>{item.message}</li>
            ))}
          </ul>
          <Link
            to="/settings/nota-fiscal"
            onClick={onClose}
            className="inline-flex min-h-[44px] items-center gap-2 rounded-md bg-amber-600 px-4 py-2 font-medium text-white hover:bg-amber-700 focus:outline-none focus:ring-2 focus:ring-amber-500 focus:ring-offset-2"
          >
            <Settings className="h-4 w-4" aria-hidden="true" />
            Abrir configuração da nota
          </Link>
        </div>
      );
    }
    if (liveInvoice && !result) {
      return renderInvoiceResult(liveInvoice);
    }
    if (result) {
      return renderInvoiceResult(result);
    }
    return renderForm();
  };

  const renderInvoiceResult = (invoice: FiscalInvoice) => {
    const authorized = invoice.status === 'AUTHORIZED';
    const processing = invoice.status === 'PROCESSING';
    return (
      <div className="space-y-4">
        <div
          role={authorized || processing ? 'status' : 'alert'}
          aria-live="polite"
          className={`rounded-lg border p-4 text-sm ${
            authorized ? 'border-emerald-200 bg-emerald-50 text-emerald-900' : processing ? 'border-blue-200 bg-blue-50 text-blue-900' : 'border-red-200 bg-red-50 text-red-900'
          }`}
        >
          <p className="flex items-start gap-2 font-semibold">
            {authorized ? (
              <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0" aria-hidden="true" />
            ) : (
              <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0" aria-hidden="true" />
            )}
            NF-e nº {invoice.invoiceNumber} (série {invoice.invoiceSeries}): {INVOICE_STATUS_LABELS[invoice.status]}
          </p>
          {invoice.statusMessage && (
            <p className="mt-2 break-words">
              {invoice.statusCode ? `Sefaz ${invoice.statusCode}: ` : ''}
              {invoice.statusMessage}
            </p>
          )}
          {invoice.environment === 'HOMOLOGATION' && (
            <p className="mt-2 text-xs">Emitida em homologação: nota de teste, sem valor fiscal.</p>
          )}
        </div>
        <div className="flex flex-col gap-2 sm:flex-row">
          {authorized && (
            <Button type="button" className="min-h-[44px]" onClick={() => handleOpenDanfe(invoice.id)}>
              <FileText className="h-4 w-4" aria-hidden="true" />
              Abrir DANFE
            </Button>
          )}
          {!authorized && !processing && (
            <Button type="button" className="min-h-[44px]" onClick={loadPreparation}>
              <RefreshCcw className="h-4 w-4" aria-hidden="true" />
              Corrigir e reenviar
            </Button>
          )}
          <Button type="button" variant="secondary" className="min-h-[44px]" onClick={onClose}>
            Fechar
          </Button>
        </div>
        {submitError && (
          <p role="alert" className="text-sm text-red-700">
            {submitError}
          </p>
        )}
      </div>
    );
  };

  const renderForm = () => {
    if (!draft) return null;
    const address = draft.recipient.address;
    const addressSummary = [
      address.street,
      address.streetNumber,
      address.district,
      address.cityName && address.stateCode ? `${address.cityName}/${address.stateCode}` : address.cityName
    ]
      .filter(Boolean)
      .join(', ');
    return (
      <form
        className="space-y-5"
        noValidate
        onSubmit={(event) => {
          event.preventDefault();
          handleEmit();
        }}
      >
        <div className="rounded-lg bg-gray-50 p-3 text-sm text-gray-700">
          <p className="font-semibold text-gray-900">{draft.sourceLabel}</p>
          <p>
            {draft.items.length} {draft.items.length === 1 ? 'item' : 'itens'} · Total da nota {formatCurrency(invoiceTotal)}
          </p>
          {preparation && preparation.existingInvoices.length > 0 && (
            <p className="mt-1 text-xs text-gray-600">
              Reenvio: os dados da última tentativa foram carregados e o mesmo número será reaproveitado.
            </p>
          )}
        </div>

        <section className="space-y-3 border-b border-gray-100 pb-4" aria-label="Cliente">
          {renderSectionHeader(
            'recipient',
            'Cliente',
            `${draft.recipient.name ?? ''} · ${formatDocument(draft.recipient.document)}`
          )}
          {isOpenSection('recipient') && (
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <FiscalFormField id="invoice-recipient-name" label="Nome completo ou razão social" error={errors['recipient.name']} className="sm:col-span-2">
                <input
                  className={FISCAL_INPUT_CLASSES}
                  value={draft.recipient.name ?? ''}
                  maxLength={60}
                  autoComplete="name"
                  onChange={(event) => updateRecipient('name', event.target.value)}
                />
              </FiscalFormField>
              <FiscalFormField id="invoice-recipient-document" label="CPF ou CNPJ" error={errors['recipient.document']}>
                <input
                  className={FISCAL_INPUT_CLASSES}
                  value={draft.recipient.document ?? ''}
                  inputMode="numeric"
                  maxLength={18}
                  onChange={(event) => updateRecipient('document', event.target.value)}
                />
              </FiscalFormField>
              <FiscalFormField id="invoice-recipient-email" label="E-mail (opcional)">
                <input
                  type="email"
                  className={FISCAL_INPUT_CLASSES}
                  value={draft.recipient.email ?? ''}
                  maxLength={60}
                  autoComplete="email"
                  onChange={(event) => updateRecipient('email', event.target.value)}
                />
              </FiscalFormField>
            </div>
          )}
        </section>

        <section className="space-y-3 border-b border-gray-100 pb-4" aria-label="Endereço do cliente">
          {renderSectionHeader('address', 'Endereço do cliente', addressSummary || 'Não informado')}
          {isOpenSection('address') && (
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-6">
              <FiscalFormField
                id="invoice-address-zip"
                label="CEP"
                error={errors['recipient.address.zipCode'] ?? errors['recipient.address.cityIbgeCode']}
                hint={lookingUpZip ? 'Buscando endereço...' : 'Ao sair do campo, preenchemos cidade e UF.'}
                className="sm:col-span-2"
              >
                <input
                  className={FISCAL_INPUT_CLASSES}
                  value={address.zipCode ?? ''}
                  inputMode="numeric"
                  autoComplete="postal-code"
                  maxLength={9}
                  onChange={(event) => updateAddress('zipCode', event.target.value)}
                  onBlur={handleZipBlur}
                />
              </FiscalFormField>
              <FiscalFormField id="invoice-address-street" label="Rua" error={errors['recipient.address.street']} className="sm:col-span-4">
                <input
                  className={FISCAL_INPUT_CLASSES}
                  value={address.street ?? ''}
                  maxLength={60}
                  autoComplete="address-line1"
                  onChange={(event) => updateAddress('street', event.target.value)}
                />
              </FiscalFormField>
              <FiscalFormField id="invoice-address-number" label="Número" error={errors['recipient.address.streetNumber']} className="sm:col-span-2">
                <input
                  className={FISCAL_INPUT_CLASSES}
                  value={address.streetNumber ?? ''}
                  maxLength={60}
                  onChange={(event) => updateAddress('streetNumber', event.target.value)}
                />
              </FiscalFormField>
              <FiscalFormField id="invoice-address-complement" label="Complemento (opcional)" className="sm:col-span-4">
                <input
                  className={FISCAL_INPUT_CLASSES}
                  value={address.complement ?? ''}
                  maxLength={60}
                  autoComplete="address-line2"
                  onChange={(event) => updateAddress('complement', event.target.value)}
                />
              </FiscalFormField>
              <FiscalFormField id="invoice-address-district" label="Bairro" error={errors['recipient.address.district']} className="sm:col-span-2">
                <input
                  className={FISCAL_INPUT_CLASSES}
                  value={address.district ?? ''}
                  maxLength={60}
                  onChange={(event) => updateAddress('district', event.target.value)}
                />
              </FiscalFormField>
              <FiscalFormField id="invoice-address-city" label="Cidade" error={errors['recipient.address.cityName']} className="sm:col-span-3">
                <input
                  className={FISCAL_INPUT_CLASSES}
                  value={address.cityName ?? ''}
                  maxLength={60}
                  autoComplete="address-level2"
                  onChange={(event) => updateAddress('cityName', event.target.value)}
                />
              </FiscalFormField>
              <FiscalFormField id="invoice-address-state" label="UF" error={errors['recipient.address.stateCode']} className="sm:col-span-1">
                <select
                  className={FISCAL_INPUT_CLASSES}
                  value={(address.stateCode ?? '').toUpperCase()}
                  onChange={(event) => updateAddress('stateCode', event.target.value)}
                >
                  <option value="">—</option>
                  {STATE_CODES.map((stateCode) => (
                    <option key={stateCode} value={stateCode}>
                      {stateCode}
                    </option>
                  ))}
                </select>
              </FiscalFormField>
            </div>
          )}
        </section>

        <section className="space-y-3 border-b border-gray-100 pb-4" aria-label="Produtos">
          {renderSectionHeader(
            'items',
            'Produtos',
            draft.items.map((item) => `${item.quantity ?? 0}× ${item.description ?? ''} (NCM ${item.ncmCode ?? '—'})`).join(' · ')
          )}
          {isOpenSection('items') && (
            <ul className="space-y-3">
              {draft.items.map((item, index) => (
                <li key={`${item.code ?? 'item'}-${index}`} className="space-y-3 rounded-lg border border-gray-200 p-3">
                  <p className="text-sm text-gray-600">
                    {item.quantity ?? 0} × {formatCurrency(item.unitPrice ?? 0)}
                    {item.code ? ` · SKU ${item.code}` : ''}
                  </p>
                  <FiscalFormField id={`invoice-item-${index}-description`} label="Descrição na nota" error={errors[`items[${index}].description`]}>
                    <input
                      className={FISCAL_INPUT_CLASSES}
                      value={item.description ?? ''}
                      maxLength={120}
                      onChange={(event) => updateItem(index, 'description', event.target.value)}
                    />
                  </FiscalFormField>
                  <FiscalFormField
                    id={`invoice-item-${index}-ncm`}
                    label="NCM (8 dígitos)"
                    error={errors[`items[${index}].ncmCode`]}
                    hint="Classificação fiscal do produto. Fica salva no produto para as próximas notas."
                  >
                    <input
                      className={FISCAL_INPUT_CLASSES}
                      value={item.ncmCode ?? ''}
                      inputMode="numeric"
                      maxLength={10}
                      onChange={(event) => updateItem(index, 'ncmCode', event.target.value)}
                    />
                  </FiscalFormField>
                </li>
              ))}
            </ul>
          )}
        </section>

        <section className="space-y-3" aria-label="Pagamento">
          {renderSectionHeader(
            'payment',
            'Pagamento',
            `${draft.paymentMethod ? PAYMENT_METHOD_LABELS[draft.paymentMethod] : 'Não informado'} · ${draft.inPerson ? 'Venda presencial' : 'Venda pela internet'}`
          )}
          {isOpenSection('payment') && (
            <div className="space-y-3">
              <FiscalFormField id="invoice-payment-method" label="Forma de pagamento" error={errors.paymentMethod}>
                <select
                  className={FISCAL_INPUT_CLASSES}
                  value={draft.paymentMethod ?? ''}
                  onChange={(event) =>
                    setDraft({ ...draft, paymentMethod: (event.target.value || null) as InvoicePaymentMethod | null })
                  }
                >
                  <option value="">Selecione</option>
                  {(Object.keys(PAYMENT_METHOD_LABELS) as InvoicePaymentMethod[]).map((method) => (
                    <option key={method} value={method}>
                      {PAYMENT_METHOD_LABELS[method]}
                    </option>
                  ))}
                </select>
              </FiscalFormField>
              <label className="flex min-h-[44px] cursor-pointer items-center gap-3 text-base text-gray-800">
                <input
                  type="checkbox"
                  className="h-5 w-5 rounded border-gray-300 text-indigo-600 focus:ring-indigo-500"
                  checked={draft.inPerson}
                  onChange={(event) => setDraft({ ...draft, inPerson: event.target.checked })}
                />
                Venda presencial (cliente comprou no local)
              </label>
            </div>
          )}
        </section>

        {submitError && (
          <p role="alert" className="flex items-start gap-2 rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-800">
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
            {submitError}
          </p>
        )}

        <div className="flex flex-col-reverse gap-2 pb-[env(safe-area-inset-bottom)] sm:flex-row sm:justify-end">
          <Button type="button" variant="secondary" className="min-h-[44px]" onClick={onClose}>
            Cancelar
          </Button>
          <Button type="submit" className="min-h-[44px]" isLoading={emitting} aria-busy={emitting}>
            <FileText className="h-4 w-4" aria-hidden="true" />
            {emitting ? 'Enviando para a Sefaz...' : 'Emitir nota fiscal'}
          </Button>
        </div>
      </form>
    );
  };

  return (
    <BaseModal isOpen={isOpen} onClose={onClose} title="Emitir nota fiscal (NF-e)" maxWidth="max-w-2xl">
      {renderBody()}
    </BaseModal>
  );
}
