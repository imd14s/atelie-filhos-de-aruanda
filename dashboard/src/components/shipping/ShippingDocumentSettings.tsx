import { useCallback, useEffect, useState } from 'react';
import { AlertTriangle, Building2, CheckCircle2, FileText, Save } from 'lucide-react';
import Button from '../ui/Button';
import { OrderService } from '../../services/OrderService';
import { fiscalErrorMessage } from '../../services/FiscalService';
import { useToast } from '../../context/ToastContext';
import { formatDocument } from '../../utils/fiscalFormat';

type ShippingModel = 'DCE' | 'NFE';

interface SenderSummary {
  name: string;
  document: string;
  cityState: string;
  zipCode: string;
}

/**
 * Lê um texto do mapa do remetente.
 *
 * @param source mapa
 * @param fieldKey chave
 * @returns texto (vazio quando ausente)
 */
const readText = (source: Record<string, unknown>, fieldKey: string): string => {
  const value = source[fieldKey];
  return typeof value === 'string' ? value : '';
};

/**
 * Documento que acompanha o pacote (declaração de conteúdo ou NF-e) e resumo do remetente,
 * que vem do cadastro da empresa.
 *
 * @returns seção da tela de frete
 */
export function ShippingDocumentSettings() {
  const { addToast } = useToast();
  const [shippingModel, setShippingModel] = useState<ShippingModel>('DCE');
  const [sender, setSender] = useState<SenderSummary | null>(null);
  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState('');

  const loadConfig = useCallback(async () => {
    try {
      const data = await OrderService.getSellerConfig();
      setShippingModel(readText(data, 'shippingModel') === 'NFE' ? 'NFE' : 'DCE');
      const city = readText(data, 'city');
      const state = readText(data, 'state');
      setSender({
        name: readText(data, 'name'),
        document: readText(data, 'company_document') || readText(data, 'document'),
        cityState: [city, state].filter(Boolean).join('/'),
        zipCode: readText(data, 'cep')
      });
    } catch {
      setSender(null);
    }
  }, []);

  useEffect(() => {
    loadConfig();
  }, [loadConfig]);

  const handleSave = async () => {
    setSaving(true);
    setSaveError('');
    try {
      await OrderService.saveSellerConfig({ shippingModel });
      addToast('Documento do envio salvo.', 'success');
    } catch (error) {
      const response = (error as { response?: { data?: { error?: string } } })?.response;
      setSaveError(response?.data?.error || fiscalErrorMessage(error, 'Não foi possível salvar. Tente novamente.'));
    } finally {
      setSaving(false);
    }
  };

  const senderIncomplete = !sender || !sender.name || !sender.zipCode || !sender.document;
  const options: { model: ShippingModel; title: string; description: string }[] = [
    {
      model: 'DCE',
      title: 'Declaração de conteúdo',
      description: 'Para vendas ao consumidor sem nota. Gerada pelo Melhor Envio com os produtos do pedido.'
    },
    {
      model: 'NFE',
      title: 'Nota fiscal (NF-e)',
      description: 'A chave da nota emitida no pedido acompanha a etiqueta.'
    }
  ];

  return (
    <section className="space-y-4 rounded-xl border border-gray-200 bg-white p-4 shadow-sm sm:p-6" aria-labelledby="shipping-document-title">
      <div>
        <h2 id="shipping-document-title" className="flex items-center gap-2 text-lg font-bold text-gray-900">
          <FileText className="h-5 w-5 text-indigo-600" aria-hidden="true" />
          Documento do envio
        </h2>
        <p className="mt-1 text-sm text-gray-600">Documento que acompanha o pacote na etiqueta do Melhor Envio.</p>
      </div>

      <div className={`rounded-lg border p-3 text-sm ${senderIncomplete ? 'border-amber-200 bg-amber-50 text-amber-900' : 'border-gray-200 bg-gray-50 text-gray-800'}`}>
        <p className="flex items-center gap-2 font-semibold">
          {senderIncomplete ? (
            <AlertTriangle className="h-4 w-4 shrink-0" aria-hidden="true" />
          ) : (
            <Building2 className="h-4 w-4 shrink-0" aria-hidden="true" />
          )}
          Remetente
        </p>
        {senderIncomplete ? (
          <p className="mt-1">Complete nome, CPF ou CNPJ e CEP nos dados da empresa para gerar etiquetas.</p>
        ) : (
          <p className="mt-1 break-words">
            {sender?.name} · {formatDocument(sender?.document)} · {sender?.cityState} · CEP {sender?.zipCode}
          </p>
        )}
        <a href="/settings/company" className="mt-2 inline-flex min-h-[44px] items-center font-semibold text-indigo-700 underline">
          Editar em Configurações › Empresa
        </a>
      </div>

      <fieldset className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        <legend className="sr-only">Documento do envio</legend>
        {options.map((option) => (
          <label
            key={option.model}
            className={`flex min-h-[44px] cursor-pointer gap-3 rounded-lg border p-3 ${
              shippingModel === option.model ? 'border-indigo-500 bg-indigo-50' : 'border-gray-300'
            }`}
          >
            <input
              type="radio"
              name="shipping-document"
              className="mt-1 h-5 w-5 text-indigo-600 focus:ring-indigo-500"
              checked={shippingModel === option.model}
              onChange={() => setShippingModel(option.model)}
            />
            <span>
              <span className="flex items-center gap-1 font-semibold text-gray-900">
                {option.title}
                {shippingModel === option.model && <CheckCircle2 className="h-4 w-4 text-indigo-600" aria-hidden="true" />}
              </span>
              <span className="mt-1 block text-sm text-gray-600">{option.description}</span>
            </span>
          </label>
        ))}
      </fieldset>

      {saveError && (
        <p role="alert" className="flex items-start gap-2 text-sm text-red-700">
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
          {saveError}
        </p>
      )}

      <Button type="button" className="min-h-[44px] w-full sm:w-auto" isLoading={saving} aria-busy={saving} onClick={handleSave}>
        <Save className="h-4 w-4" aria-hidden="true" />
        Salvar documento do envio
      </Button>
    </section>
  );
}
