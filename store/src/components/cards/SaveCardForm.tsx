import React, { useCallback, useMemo, useState } from 'react';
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
  // Qual SecureField está focado, para aplicar a borda dourada.
  // `:focus-within` do CSS NÃO detecta foco dentro do iframe cross-origin do MP,
  // então a borda dourada de foco é dirigida pelos eventos onFocus/onBlur que os
  // próprios SecureFields emitem. Os handlers PRECISAM ser estáveis (useCallback):
  // onFocus/onBlur entram nas deps do useEffect interno do SecureField e, se
  // recriados a cada render, remontariam o iframe.
  const [focusedField, setFocusedField] = useState<'number' | 'expiration' | 'cvv' | null>(null);
  const handleFocusNumber = useCallback(() => setFocusedField('number'), []);
  const handleFocusExpiration = useCallback(() => setFocusedField('expiration'), []);
  const handleFocusCvv = useCallback(() => setFocusedField('cvv'), []);
  const handleBlurField = useCallback(() => setFocusedField(null), []);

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

  // Classes replicadas do bloco "Informações de Contato" do checkout (padrão
  // oficial de formulário da loja): label discreto azul/60 + campo com borda
  // azul/10 discreta, virando dourada (com anel suave) quando o campo está
  // focado. min-h garante que o iframe não colapse.
  const labelClass = 'block font-lato text-[11px] uppercase tracking-wider text-[var(--azul-profundo)]/60 font-bold ml-1';
  const fieldBoxBase = 'w-full border bg-white px-5 py-3.5 min-h-[50px] font-lato text-sm outline-none transition-all duration-200';
  // Exatamente UMA classe de cor de borda por estado (evita conflito de cascata
  // entre azul/10 e dourado quando ambas estão presentes).
  const fieldBoxIdle = 'border-[var(--azul-profundo)]/10';
  const fieldBoxFocused = 'border-[var(--dourado-suave)] ring-1 ring-[var(--dourado-suave)]/20';
  const fieldBoxClass = (field: 'number' | 'expiration' | 'cvv') =>
    `${fieldBoxBase} ${focusedField === field ? fieldBoxFocused : fieldBoxIdle}`;
  // `uppercase` força o texto digitado em maiúsculas (nome impresso no cartão),
  // mesmo que o usuário digite minúsculo; `placeholder:normal-case` mantém o
  // placeholder legível. O .mp-cardform-uppercase do index.css só cobre o Brick
  // do checkout, não este form — por isso o uppercase fica aqui na classe.
  const inputClass = 'w-full border border-[var(--azul-profundo)]/10 bg-white px-5 py-3.5 font-lato text-sm uppercase placeholder:normal-case outline-none focus:border-[var(--dourado-suave)] focus:ring-1 focus:ring-[var(--dourado-suave)]/20 transition-all duration-200';

  return (
    <form onSubmit={handleSubmit} className="grid grid-cols-1 md:grid-cols-12 gap-6">
      <div className="md:col-span-12 space-y-1.5 group">
        <label htmlFor="saveCardNumber" className={labelClass}>Número do Cartão</label>
        <div id="saveCardNumber" className={fieldBoxClass('number')}>
          <CardNumber placeholder="0000 0000 0000 0000" style={fieldStyle} onFocus={handleFocusNumber} onBlur={handleBlurField} />
        </div>
      </div>

      <div className="md:col-span-6 space-y-1.5 group">
        <label htmlFor="saveCardExpiration" className={labelClass}>Vencimento</label>
        <div id="saveCardExpiration" className={fieldBoxClass('expiration')}>
          <ExpirationDate placeholder="MM/AA" style={fieldStyle} onFocus={handleFocusExpiration} onBlur={handleBlurField} />
        </div>
      </div>

      <div className="md:col-span-6 space-y-1.5 group">
        <label htmlFor="saveCardCvv" className={labelClass}>CVV</label>
        <div id="saveCardCvv" className={fieldBoxClass('cvv')}>
          <SecurityCode placeholder="000" style={fieldStyle} onFocus={handleFocusCvv} onBlur={handleBlurField} />
        </div>
      </div>

      <div className="md:col-span-12 space-y-1.5 group">
        <label htmlFor="saveCardholderName" className={labelClass}>Titular</label>
        <input
          id="saveCardholderName"
          type="text"
          value={cardholderName}
          onChange={(changeEvent) => setCardholderName(changeEvent.target.value)}
          placeholder="COMO IMPRESSO NO CARTÃO"
          aria-label="Titular do cartão"
          autoComplete="cc-name"
          className={inputClass}
        />
      </div>

      {formError && (
        <p className="md:col-span-12 text-xs text-red-600 font-medium ml-1">{formError}</p>
      )}

      <button
        type="submit"
        disabled={busy}
        className="md:col-span-12 w-full flex items-center justify-center gap-2 bg-[var(--azul-profundo)] text-white py-3.5 font-lato text-sm font-semibold uppercase tracking-widest hover:bg-[#0a1e33] transition-colors disabled:opacity-60 disabled:cursor-not-allowed"
      >
        {busy ? <Loader2 size={16} className="animate-spin" /> : null}
        {busy ? 'Validando…' : submitLabel}
      </button>
    </form>
  );
};

export default SaveCardForm;
