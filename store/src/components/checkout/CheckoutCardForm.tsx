import React, { useCallback, useMemo, useState, useImperativeHandle, forwardRef, useRef } from 'react';
import { CardNumber, ExpirationDate, SecurityCode, createCardToken } from '@mercadopago/sdk-react';

/** Shape retornado pelo SDK no evento binChange do CardNumber. */
interface BinChangeArg {
  field: string;
  bin?: string;
}

/** Shape retornado pelo SDK no evento validityChange do CardNumber. */
interface ValidityChangeArg {
  field: string;
  errorMessages: { message: string; cause: string }[];
}

/** Prefixo para logs de diagnóstico — facilitar filtro no console do browser. */
const DIAG_LOG = '[CheckoutCardForm]';

export interface CheckoutCardFormHandle {
  /** Tokeniza o cartão e retorna token + payment_method_id. Retorna null em falha. */
  getToken: () => Promise<{ token: string; paymentMethodId: string } | null>;
}

interface CheckoutCardFormProps {
  /** Callback emitido quando o BIN (primeiros 6 dígitos) muda. Permite ao pai buscar parcelas. */
  onBinChange?: (bin: string) => void;
  /** Se true, exibe checkbox "Salvar este cartão". Default: true. */
  showSaveCardCheckbox?: boolean;
  /** Valor controlado do checkbox salvar cartão. */
  saveCard?: boolean;
  /** Callback quando o checkbox salvar cartão muda. */
  onSaveCardChange?: (value: boolean) => void;
}

/**
 * Formulário de cartão para o checkout usando SecureFields do
 * `@mercadopago/sdk-react` (mesmo padrão do SaveCardForm em /perfil/cartoes).
 * Diferente do SaveCardForm:
 * - Não tem botão de submit (o checkout tem seu próprio "Finalizar Pedido")
 * - Expõe `getToken()` via ref (useImperativeHandle) para o pai chamar no submit
 * - Emite `onBinChange` quando os primeiros 6 dígitos são detectados
 * - Checkbox opcional "Salvar este cartão" controlado pelo pai
 *
 * Espera: onBinChange para notificar BIN ao pai; getToken via ref para tokenização.
 * Retorna: três iframes PCI (número, vencimento, CVV) + input HTML do titular + checkbox salvar.
 */
const CheckoutCardForm = forwardRef<CheckoutCardFormHandle, CheckoutCardFormProps>(({
  onBinChange,
  showSaveCardCheckbox = true,
  saveCard = false,
  onSaveCardChange,
}, formRef) => {
  const [cardholderName, setCardholderName] = useState<string>('');
  const [formError, setFormError] = useState<string | null>(null);
  const [tokenizing, setTokenizing] = useState<boolean>(false);
  const [focusedField, setFocusedField] = useState<'number' | 'expiration' | 'cvv' | null>(null);

  // Ref para o BIN atual — evita que handleBinChange dependa de state e
  // recrie a cada mudança de BIN, o que faria o iframe remontar.
  const currentBinRef = useRef<string>('');
  // Refs estáveis para callbacks do pai — evita que mudanças de referência
  // entrem no useEffect do SecureField e remontem o iframe.
  // Atribuição síncrona no corpo do render (sem useEffect) garante que o ref
  // sempre aponta para a versão mais recente, sem janela de desatualização.
  const onBinChangeRef = useRef(onBinChange);
  onBinChangeRef.current = onBinChange;
  const onSaveCardChangeRef = useRef(onSaveCardChange);
  onSaveCardChangeRef.current = onSaveCardChange;

  const handleFocusNumber = useCallback(() => setFocusedField('number'), []);
  const handleFocusExpiration = useCallback(() => setFocusedField('expiration'), []);
  const handleFocusCvv = useCallback(() => setFocusedField('cvv'), []);
  const handleBlurField = useCallback(() => setFocusedField(null), []);

  const fieldStyle = useMemo(() => ({
    color: '#0f2A44',
    fontFamily: 'Lato, sans-serif',
    fontSize: '14px',
    placeholderColor: '#9ca3af',
  }), []);

  /**
   * Callback de BIN do CardNumber. O SDK chama quando o BIN muda de
   * inválido → válido ou válido → inválido. Usa refs internas para ter
   * referência estável (sem deps de state/props) — se dependesse de
   * currentBin/onBinChange, a mudança de referência entraria no useEffect
   * do SecureField e remontaria o iframe, apagando o que o usuário digitou.
   */
  const handleBinChange = useCallback((binData: BinChangeArg) => {
    const bin = binData?.bin || '';
    console.warn(DIAG_LOG, 'binChange disparado pelo SDK:', { field: binData?.field, bin, binLength: bin.length });
    if (bin.length >= 6 && bin !== currentBinRef.current) {
      currentBinRef.current = bin;
      console.warn(DIAG_LOG, 'BIN válido (>=6), repassando ao pai:', bin);
      onBinChangeRef.current?.(bin);
    } else if (bin.length < 6) {
      console.warn(DIAG_LOG, 'BIN curto demais (<6), ignorando. binLength:', bin.length);
    } else {
      console.warn(DIAG_LOG, 'BIN repetido (igual ao anterior), ignorando.');
    }
  }, []);

  /**
   * Callback de validação do CardNumber. O SDK chama quando o campo
   * se torna válido (Luhn OK, comprimento OK) ou inválido.
   * Se binChange falhar silenciosamente, este evento confirma que o
   * iframe está vivo e funcional.
   */
  const handleValidityChange = useCallback((data: ValidityChangeArg) => {
    const isValid = data.errorMessages.length === 0;
    console.warn(DIAG_LOG, 'validityChange:', { field: data.field, isValid, errorCount: data.errorMessages.length, errors: data.errorMessages });
    if (isValid && currentBinRef.current.length >= 6) {
      console.warn(DIAG_LOG, 'Campo válido + BIN disponível. BIN:', currentBinRef.current);
      onBinChangeRef.current?.(currentBinRef.current);
    }
  }, []);

  /**
   * Tokeniza o cartão via createCardToken. Chamado pelo pai através do ref.
   * Valida o nome do titular antes de chamar o SDK.
   * Retorna: { token, paymentMethodId } ou null em caso de falha.
   */
  const getToken = useCallback(async (): Promise<{ token: string; paymentMethodId: string } | null> => {
    setFormError(null);
    const trimmedName = cardholderName.trim();
    if (trimmedName.length < 3) {
      setFormError('Informe o nome do titular como impresso no cartão.');
      return null;
    }

    setTokenizing(true);
    try {
      const tokenResult = await createCardToken({ cardholderName: trimmedName.toUpperCase() });
      if (!tokenResult?.id) {
        setFormError('Não foi possível validar o cartão. Verifique os dados e tente novamente.');
        return null;
      }
      return {
        token: tokenResult.id,
        paymentMethodId: (tokenResult as Record<string, unknown>).payment_method_id as string || '',
      };
    } catch (tokenizationError) {
      console.error('[CheckoutCardForm] Falha ao tokenizar:', tokenizationError);
      setFormError('Falha ao validar o cartão. Confira número, validade e CVV.');
      return null;
    } finally {
      setTokenizing(false);
    }
  }, [cardholderName]);

  useImperativeHandle(formRef, () => ({ getToken }), [getToken]);

  const labelClass = 'block font-lato text-[11px] uppercase tracking-wider text-[var(--azul-profundo)]/60 font-bold ml-1';
  const fieldBoxBase = 'w-full border bg-white px-5 h-[50px] font-lato text-sm outline-none transition-all duration-200 flex items-center';
  const fieldBoxIdle = 'border-[var(--azul-profundo)]/10';
  const fieldBoxFocused = 'border-[var(--dourado-suave)] ring-1 ring-[var(--dourado-suave)]/20';
  const fieldBoxClass = (field: 'number' | 'expiration' | 'cvv') =>
    `${fieldBoxBase} ${focusedField === field ? fieldBoxFocused : fieldBoxIdle}`;
  const inputClass = 'w-full border border-[var(--azul-profundo)]/10 bg-white px-5 py-3.5 h-[50px] font-lato text-sm uppercase placeholder:normal-case outline-none focus:border-[var(--dourado-suave)] focus:ring-1 focus:ring-[var(--dourado-suave)]/20 transition-all duration-200';

  return (
    <div className="grid grid-cols-1 md:grid-cols-12 gap-6">
      <div className="md:col-span-12 space-y-1.5 group">
        <label htmlFor="checkoutCardNumber" className={labelClass}>Número do Cartão</label>
        <div id="checkoutCardNumber" className={fieldBoxClass('number')}>
        <CardNumber
          placeholder="0000 0000 0000 0000"
          style={fieldStyle}
          onFocus={handleFocusNumber}
          onBlur={handleBlurField}
          onBinChange={handleBinChange}
          onValidityChange={handleValidityChange}
        />
        </div>
      </div>

      <div className="md:col-span-6 space-y-1.5 group">
        <label htmlFor="checkoutCardExpiration" className={labelClass}>Vencimento</label>
        <div id="checkoutCardExpiration" className={fieldBoxClass('expiration')}>
          <ExpirationDate placeholder="MM/AA" style={fieldStyle} onFocus={handleFocusExpiration} onBlur={handleBlurField} />
        </div>
      </div>

      <div className="md:col-span-6 space-y-1.5 group">
        <label htmlFor="checkoutCardCvv" className={labelClass}>CVV</label>
        <div id="checkoutCardCvv" className={fieldBoxClass('cvv')}>
          <SecurityCode placeholder="000" style={fieldStyle} onFocus={handleFocusCvv} onBlur={handleBlurField} />
        </div>
      </div>

      <div className="md:col-span-12 space-y-1.5 group">
        <label htmlFor="checkoutCardholderName" className={labelClass}>Titular</label>
        <input
          id="checkoutCardholderName"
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

      {tokenizing && (
        <p className="md:col-span-12 text-xs text-[var(--dourado-suave)] font-medium ml-1 animate-pulse">Validando cartão…</p>
      )}

  {showSaveCardCheckbox && onSaveCardChange && (
    <div className="md:col-span-12">
      <label className="flex items-center gap-2 cursor-pointer">
        <input
          type="checkbox"
          checked={saveCard}
          onChange={(event) => onSaveCardChangeRef.current?.(event.target.checked)}
          className="accent-[var(--azul-profundo)]"
        />
            <span className="font-lato text-[10px] uppercase tracking-widest text-[var(--azul-profundo)]/60">
              Salvar este cartão para futuras compras
            </span>
          </label>
        </div>
      )}
    </div>
  );
});

CheckoutCardForm.displayName = 'CheckoutCardForm';

export default CheckoutCardForm;
