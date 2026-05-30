import React, { useMemo, useState } from 'react';
import { CardNumber, ExpirationDate, SecurityCode, createCardToken } from '@mercadopago/sdk-react';
import { Loader2 } from 'lucide-react';

interface SaveCardFormProps {
  /**
   * Callback invocado quando o token do cartão é gerado com sucesso.
   * Recebe o ID do token MP — o consumidor deve repassá-lo a
   * `cardService.saveCard(token)` para persistir.
   */
  onTokenize: (token: string) => Promise<void>;
  /** Indica se o consumidor está em processo de salvar. Desabilita o botão. */
  saving: boolean;
  /** Texto opcional do botão. Default: "Salvar Cartão". */
  submitLabel?: string;
}

/**
 * Formulário de tokenização de cartão usando os SecureFields do
 * `@mercadopago/sdk-react`. Em contraste com o `<CardPayment>` Brick, NÃO exibe
 * amount, NÃO exibe seletor de parcelas e NÃO dispara cobrança — apenas gera
 * o token MP via `createCardToken({ cardholderName })`, que o pai usa para
 * registrar o cartão via `POST /api/customer/cards`.
 *
 * Espera: `onTokenize` para receber o token gerado.
 * Retorna: três iframes PCI (número, vencimento, CVV) + input HTML do titular
 *          + botão "Salvar Cartão" customizado, sem qualquer menção a valor.
 */
const SaveCardForm: React.FC<SaveCardFormProps> = ({ onTokenize, saving, submitLabel = 'Salvar Cartão' }) => {
  const [cardholderName, setCardholderName] = useState<string>('');
  const [formError, setFormError] = useState<string | null>(null);
  const [tokenizing, setTokenizing] = useState<boolean>(false);

  // Estilo dos iframes PCI — alinhado com a paleta do site. Apenas chaves
  // documentadas no FieldStyle do SDK (text-transform NÃO é suportada).
  //
  // CRÍTICO: precisa ser memoizado. Os componentes SecureField (CardNumber,
  // ExpirationDate, SecurityCode) incluem `style` no array de dependências do
  // useEffect interno que monta o iframe. Um objeto recriado a cada render
  // (este componente re-renderiza a cada tecla no campo Titular e em cada
  // mudança de erro/loading) faz o iframe desmontar e remontar a cada render,
  // perdendo foco/conteúdo e quebrando a formatação dos campos.
  const fieldStyle = useMemo(() => ({
    color: '#0f2A44',
    fontFamily: 'Lato, sans-serif',
    fontSize: '14px',
    placeholderColor: '#9ca3af',
  }), []);

  /**
   * Captura o submit do form, valida o titular e dispara `createCardToken`.
   * Em caso de sucesso, repassa o token ao pai via `onTokenize`.
   */
  const handleSubmit = async (submitEvent: React.FormEvent<HTMLFormElement>) => {
    submitEvent.preventDefault();
    setFormError(null);

    const trimmedName = cardholderName.trim();
    if (trimmedName.length < 3) {
      setFormError('Informe o nome do titular como impresso no cartão.');
      return;
    }

    setTokenizing(true);
    try {
      const tokenResult = await createCardToken({ cardholderName: trimmedName.toUpperCase() });
      if (!tokenResult?.id) {
        setFormError('Não foi possível validar o cartão. Verifique os dados e tente novamente.');
        return;
      }
      await onTokenize(tokenResult.id);
    } catch (tokenizationError) {
      console.error('[SaveCardForm] Falha ao tokenizar:', tokenizationError);
      setFormError('Falha ao validar o cartão. Confira número, validade e CVV.');
    } finally {
      setTokenizing(false);
    }
  };

  const busy = saving || tokenizing;

  return (
    <form onSubmit={handleSubmit} className="space-y-5">
      <div>
        <label htmlFor="saveCardNumber" className="block text-xs font-bold uppercase tracking-widest text-[var(--azul-profundo)] mb-1.5">
          Número do Cartão
        </label>
        <div
          id="saveCardNumber"
          className="border border-gray-300 rounded-md px-3 py-2.5 min-h-[42px] bg-white focus-within:border-[var(--dourado-suave)]"
        >
          <CardNumber placeholder="0000 0000 0000 0000" style={fieldStyle} />
        </div>
      </div>

      <div className="grid grid-cols-2 gap-4">
        <div>
          <label htmlFor="saveCardExpiration" className="block text-xs font-bold uppercase tracking-widest text-[var(--azul-profundo)] mb-1.5">
            Vencimento
          </label>
          <div
            id="saveCardExpiration"
            className="border border-gray-300 rounded-md px-3 py-2.5 min-h-[42px] bg-white focus-within:border-[var(--dourado-suave)]"
          >
            <ExpirationDate placeholder="MM/AA" style={fieldStyle} />
          </div>
        </div>
        <div>
          <label htmlFor="saveCardCvv" className="block text-xs font-bold uppercase tracking-widest text-[var(--azul-profundo)] mb-1.5">
            CVV
          </label>
          <div
            id="saveCardCvv"
            className="border border-gray-300 rounded-md px-3 py-2.5 min-h-[42px] bg-white focus-within:border-[var(--dourado-suave)]"
          >
            <SecurityCode placeholder="000" style={fieldStyle} />
          </div>
        </div>
      </div>

      <div>
        <label htmlFor="saveCardholderName" className="block text-xs font-bold uppercase tracking-widest text-[var(--azul-profundo)] mb-1.5">
          Titular
        </label>
        <input
          id="saveCardholderName"
          type="text"
          value={cardholderName}
          onChange={(changeEvent) => setCardholderName(changeEvent.target.value)}
          placeholder="COMO IMPRESSO NO CARTÃO"
          autoComplete="cc-name"
          className="w-full border border-gray-300 rounded-md px-3 py-2.5 text-sm uppercase placeholder:normal-case focus:border-[var(--dourado-suave)] outline-none"
        />
      </div>

      {formError && (
        <p className="text-xs text-red-600 font-medium">{formError}</p>
      )}

      <button
        type="submit"
        disabled={busy}
        className="w-full flex items-center justify-center gap-2 bg-[var(--azul-profundo)] text-white py-3 rounded text-sm font-semibold uppercase tracking-widest hover:bg-[#0a1e33] transition-colors disabled:opacity-60 disabled:cursor-not-allowed"
      >
        {busy ? <Loader2 size={16} className="animate-spin" /> : null}
        {busy ? 'Validando…' : submitLabel}
      </button>
    </form>
  );
};

export default SaveCardForm;
