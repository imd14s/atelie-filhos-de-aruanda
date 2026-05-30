import React, { useState, useEffect, useMemo, useRef } from 'react';
import { CardPayment, useCardPaymentBrick } from '@mercadopago/sdk-react';

interface CardPaymentBrickProps {
  /** id do container DOM. Único por instância para não colidir entre rotas. */
  brickId: string;
  /**
   * Amount inicial. O Brick é montado UMA vez com esse valor — mudanças
   * subsequentes em `currentAmount` são propagadas via `update({amount})` sem
   * desmontar o iframe (padrão da v0.2 / API `cardForm.update`).
   */
  initialAmount: number;
  /** Se informado, dispara `update({amount})` quando muda — sem re-render do Brick. */
  currentAmount?: number;
  customerEmail?: string;
  hidePaymentButton?: boolean;
  hideFormTitle?: boolean;
  maxInstallments?: number;
  /** Substitui o texto do botão "Pagar" (ex: "Salvar Cartão"). */
  submitText?: string;
  onSubmit: (cardFormData: {
    token?: string;
    payment_method_id?: string;
    issuer_id?: string;
    installments?: number;
  }) => Promise<void>;
  onError?: (brickError: unknown) => void;
  onReady?: () => void;
}

/**
 * Wrapper estável do `<CardPayment>` do @mercadopago/sdk-react.
 *
 * Por que existe: o `useEffect` interno do Brick (sdk-react/.../cardPayment/index.js:55)
 * declara deps em `[initialization, customization, onBinChange, onReady, onError, onSubmit]`.
 * Passar objetos literais / funções anônimas como prop fazia o Brick desmontar e
 * remontar a cada re-render do componente pai (qualquer setState — toast, foco,
 * digitar o CEP) — apagando o que o usuário havia digitado.
 *
 * Estratégia aplicada aqui (alinhada com o que a v0.2 fazia via `mp.cardForm`):
 * 1. `initialAmount` e `customerEmail` são capturados UMA vez via `useState`
 *    inicializer e nunca recriam o objeto `initialization`.
 * 2. `customization` memoizada por flags estáveis (hidePaymentButton, etc).
 * 3. `currentAmount` (opcional) dispara `useCardPaymentBrick().update({amount})`
 *    via `useEffect` — atualiza o valor DENTRO do Brick sem desmontar o iframe.
 * 4. `customVariables` e `texts` usam apenas propriedades documentadas em
 *    sdk-js/docs/bricks/card-payment.md (sem inventar nomes que disparam warning).
 *
 * Espera: props estáveis (handlers via useCallback no pai).
 * Retorna: o `<CardPayment>` configurado.
 */
const CardPaymentBrick: React.FC<CardPaymentBrickProps> = ({
  brickId,
  initialAmount,
  currentAmount,
  customerEmail,
  hidePaymentButton = false,
  hideFormTitle = true,
  maxInstallments,
  submitText,
  onSubmit,
  onError,
  onReady,
}) => {
  // Trava amount e email no momento da PRIMEIRA renderização deste componente.
  // useState lazy initializer garante que Math.max(initialAmount, 1) é avaliado
  // só uma vez — não a cada render do pai.
  const [lockedAmount] = useState<number>(() => Math.max(initialAmount, 1));
  const [lockedEmail] = useState<string | undefined>(() => customerEmail || undefined);

  const initialization = useMemo(() => ({
    amount: lockedAmount,
    payer: { email: lockedEmail },
  }), [lockedAmount, lockedEmail]);

  const customization = useMemo(() => {
    // Apenas customVariables e texts DOCUMENTADOS em
    // https://github.com/mercadopago/sdk-js/blob/main/docs/bricks/card-payment.md
    // Inventar nomes (ex: formInputsTextColor) ou valores sem unidade ('0') dispara
    // warnings no console em cada montagem do Brick.
    const visual = {
      hidePaymentButton,
      hideFormTitle,
      style: {
        theme: 'default' as const,
        customVariables: {
          // `baseColor` é a cor de destaque do Brick e controla a BORDA DO INPUT
          // EM FOCO. Em dourado para o foco ficar dourado (o foco não vem do
          // outlineSecondaryColor, como se viu na prática). O botão "Pagar" do MP
          // fica oculto no checkout (hidePaymentButton), então não há botão
          // visível para dourar.
          baseColor: '#C9A24D',              // dourado-suave — borda em foco
          baseColorFirstVariant: '#C9A24D',  // dourado-suave
          baseColorSecondVariant: '#0f2A44',
          // Borda dos inputs em REPOUSO (outline) — discreta (azul/10 ~ alpha 1A).
          outlinePrimaryColor: '#0f2A441A',
          outlineSecondaryColor: '#C9A24D',
          errorColor: '#dc2626',
          successColor: '#16a34a',
          buttonTextColor: '#FFFFFF',
          formBackgroundColor: '#FFFFFF',
          formInputsTextTransform: 'uppercase', // alinha com .uppercase do CSS do site
        },
      },
      texts: {
        cardNumber: { label: 'NÚMERO DO CARTÃO' },
        // Sobrescreve o placeholder padrão 'mm/aa' do SDK para 'MM/AA' —
        // `formInputsTextTransform: 'uppercase'` afeta o valor digitado dentro
        // do iframe, mas NÃO o placeholder herdado dos textos default do MP.
        expirationDate: { label: 'VENCIMENTO', placeholder: 'MM/AA' },
        securityCode: { label: 'CVV' },
        cardholderName: { label: 'TITULAR', placeholder: 'COMO IMPRESSO NO CARTÃO' },
        ...(submitText ? { formSubmit: submitText } : {}),
      },
    };
    return {
      visual: visual as unknown as object,
      paymentMethods: { maxInstallments: maxInstallments || undefined },
    };
  }, [hidePaymentButton, hideFormTitle, maxInstallments, submitText]);

  // Sincroniza amount via update() — sem remontar o iframe. Padrão idêntico ao
  // `cardForm.update('amount', total)` que a v0.2 já usava.
  const { update } = useCardPaymentBrick();
  const updateRef = useRef(update);
  useEffect(() => { updateRef.current = update; });

  useEffect(() => {
    if (currentAmount === undefined) return;
    const newAmount = Math.max(currentAmount, 1);
    if (newAmount === lockedAmount) return;
    try {
      updateRef.current({ amount: newAmount });
    } catch (updateError) {
      // O Brick pode ainda não ter terminado de montar quando o pai já recalcula
      // total — o controller global ainda não foi instalado pelo sdk-react. Ignorar
      // (na próxima mudança válida o update será aplicado).
      console.warn('[CardPaymentBrick] update(amount) falhou (Brick ainda inicializando):', updateError);
    }
  }, [currentAmount, lockedAmount]);

  // Wrapper class "mp-cardform-uppercase" alvo da regra CSS em store/src/index.css
  // que força text-transform: uppercase em qualquer <input> visível fora do iframe
  // do Mercado Pago — principalmente o campo "Titular do Cartão" (cardholderName),
  // que na sdk-react@1.0.7 é renderizado como input HTML normal (não PCI iframe).
  // Para os campos PCI (número, vencimento, CVV) que ficam em iframes cross-origin,
  // o uppercase é entregue via `customVariables.formInputsTextTransform` acima —
  // CSS externo não atravessa o iframe.
  return (
    <div className="mp-cardform-uppercase">
      <CardPayment
        id={brickId}
        initialization={initialization}
        customization={customization}
        onReady={onReady}
        onSubmit={onSubmit}
        onError={onError}
      />
    </div>
  );
};

export default CardPaymentBrick;
